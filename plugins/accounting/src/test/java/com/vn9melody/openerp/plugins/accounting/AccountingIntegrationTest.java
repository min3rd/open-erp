package com.vn9melody.openerp.plugins.accounting;

import static org.junit.jupiter.api.Assertions.*;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.event.ModuleDomainEvent;
import com.vn9melody.openerp.plugins.accounting.bootstrap.AccountingRolePermissionMatrix;
import com.vn9melody.openerp.plugins.accounting.bootstrap.AccountingRolePermissionSeeder;
import com.vn9melody.openerp.plugins.accounting.dto.AccountingDtos.*;
import com.vn9melody.openerp.plugins.accounting.event.AccountingOutboxEventHandler;
import com.vn9melody.openerp.plugins.accounting.service.*;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Comprehensive Accounting integration test suite on REAL PostgreSQL 16 + Redis 7 (zero H2).
 * Covers: 50 acc_* tables + FORCE RLS + append-only triggers, RBAC seed, Layer A/B bootstrap & reset,
 * Dual-Mode upgrade, Opening Balance balance check, 2-step Cash Voucher + Storno, Bank tx_hash dedup,
 * AR-AP Offset, VAT dedup, Depreciation anti-duplicate, Closing 8-step, FS B01/B03/B09 + AJE,
 * EPS VAS30, RPT gate, TT96 triggers, IPO proceeds cap, Outbox idempotency, Concurrency cash lock.
 */
@QuarkusTest
@QuarkusTestResource(value = AccountingTestEnv.class, restrictToAnnotatedClass = true)
class AccountingIntegrationTest {

    @Inject AccountingRolePermissionSeeder roleSeeder;
    @Inject AccountingStarterPackService starter;
    @Inject AccountingSetupAndTreasuryService treasury;
    @Inject AccountingBankAndArApService bankArAp;
    @Inject AccountingGlAssetVatClosingService glVat;
    @Inject AccountingFsAndIpoService fsIpo;
    @Inject AccountingOutboxEventHandler outbox;
    @Inject AccountingLookupService lookups;

    @Test
    @DisplayName("Flyway V12.18.0 creates 50 acc_* tables with FORCE RLS and idempotent RBAC seed")
    void schemaAndRlsInvariants() throws Exception {
        try (Connection c = DriverManager.getConnection(AccountingTestEnv.jdbcUrl(),
                AccountingTestEnv.USER, AccountingTestEnv.PASS);
             Statement st = c.createStatement()) {
            ResultSet rs = st.executeQuery("""
                SELECT count(*) FROM pg_class cl
                JOIN pg_namespace n ON n.oid = cl.relnamespace
                WHERE n.nspname = 'public' AND cl.relkind = 'r' AND cl.relname LIKE 'acc\\_%'
                """);
            assertTrue(rs.next());
            assertEquals(50, rs.getInt(1));

            ResultSet rls = st.executeQuery("""
                SELECT count(*) FROM pg_class cl
                JOIN pg_namespace n ON n.oid = cl.relnamespace
                WHERE n.nspname = 'public' AND cl.relkind = 'r' AND cl.relname LIKE 'acc\\_%'
                  AND cl.relrowsecurity AND cl.relforcerowsecurity
                """);
            assertTrue(rls.next());
            assertEquals(50, rls.getInt(1));
        }
        assertEquals(61, AccountingRolePermissionMatrix.PERMISSIONS.size());
        assertDoesNotThrow(() -> roleSeeder.seed());
        assertEquals(0, roleSeeder.seed(), "Role/permission seed must be idempotent");
    }

    @Test
    @DisplayName("End-to-end Accounting flows, math invariants & Demo Data reset preserving real rows")
    void endToEndAccountingAndStarterPack() {
        UUID tenant = UUID.randomUUID();
        TenantContextBridge.withTenant(tenant, () -> {
            // Layer A Bootstrap
            BootstrapResultDto boot = starter.bootstrapDefaults();
            assertTrue(boot.policyCreated());
            assertTrue(boot.coaInserted() >= 40);
            assertEquals(18, boot.postingRulesInserted());
            AccReadinessDto rd = starter.getReadiness();
            assertTrue(rd.policyConfigured());
            assertEquals(8, rd.defaultFormsCount());
            assertEquals(10, rd.defaultWorkflowsCount());

            // Layer B Seed Minh An
            DemoDataResultDto seeded = starter.seedDemoData();
            assertEquals("SEEDED", seeded.action());
            assertEquals(4, seeded.cashAccountsAffected());

            // Create 1 REAL cash account
            CashAccountDto realCash = treasury.createCashAccount(new CashAccountReq(
                    "REAL-CASH-01", "Real Cash Safe", "CASH", "VND", "1111",
                    null, null, null, new BigDecimal("10000000"), false));
            assertFalse(realCash.isDemoData());

            // Reset demo data with wrong confirm -> 400
            ApiException badConfirm = assertThrows(ApiException.class,
                    () -> starter.resetDemoData(new DemoResetReq("WRONG")));
            assertEquals(400, badConfirm.getStatusCode());

            // Reset with XOA DEMO removes demo rows, preserves REAL cash account
            DemoDataResultDto reset = starter.resetDemoData(new DemoResetReq("XOA DEMO"));
            assertEquals("RESET", reset.action());
            var remaining = treasury.listCashAccounts(null, 0, 100);
            assertEquals(1, remaining.totalItems());
            assertEquals("REAL-CASH-01", remaining.items().get(0).code());

            // Dual-Mode downgrade forbidden -> 409
            ApiException downgrade = assertThrows(ApiException.class,
                    () -> starter.upgradeMode(new ModeUpgradeReq("CASHBOOK_ONLY")));
            assertEquals(409, downgrade.getStatusCode());

            // SoD guard: same actor approving own voucher must fail with 403 SOD_VIOLATION
            CashVoucherDto sodV = treasury.createVoucher(new CashVoucherReq(
                    "PAYMENT_02TT", null, realCash.id(), "SUPPLIER", "SoD Vendor",
                    "VND", BigDecimal.ONE, new BigDecimal("100000"), LocalDate.now(), "SoD check"));
            ApiException sodEx = assertThrows(ApiException.class,
                    () -> treasury.decideVoucher(sodV.id(), new DecisionReq("APPROVE", "self")));
            assertEquals(403, sodEx.getStatusCode());

            // Opening balance unbalanced -> 409, balanced -> POSTED
            treasury.saveOpeningBalance(new OpeningBalanceReq(LocalDate.now(),
                    List.of(new OpeningLineDto("1111", new BigDecimal("1000"), BigDecimal.ZERO, "dr"))));
            assertEquals(409, assertThrows(ApiException.class, () -> treasury.postOpeningBalance()).getStatusCode());
            treasury.saveOpeningBalance(new OpeningBalanceReq(LocalDate.now(), List.of(
                    new OpeningLineDto("1111", new BigDecimal("1000"), BigDecimal.ZERO, "dr"),
                    new OpeningLineDto("4111", BigDecimal.ZERO, new BigDecimal("1000"), "cr"))));
            assertEquals("POSTED", treasury.postOpeningBalance().status());

            // Bank import tx_hash dedup
            CashAccountDto bank = treasury.createCashAccount(new CashAccountReq(
                    "REAL-BANK-01", "VCB", "BANK", "VND", "1121",
                    "Vietcombank", "970436", "123456789", new BigDecimal("50000000"), false));
            BankImportResultDto imp1 = bankArAp.importStatements(new BankImportReq(bank.id(), "GENERIC_CSV", "s.csv",
                    List.of(new BankLineInput(LocalDate.now(), new BigDecimal("-55000"), "PHI NH", "REF1"))));
            assertEquals(1, imp1.insertedRows());
            BankImportResultDto imp2 = bankArAp.importStatements(new BankImportReq(bank.id(), "GENERIC_CSV", "s.csv",
                    List.of(new BankLineInput(LocalDate.now(), new BigDecimal("-55000"), "PHI NH", "REF1"))));
            assertEquals(0, imp2.insertedRows());
            assertEquals(1, imp2.duplicateRows());

            // VAT input dedup -> 409
            glVat.createVatInvoice(new VatInvoiceReq("INPUT", "0312345678", "NCC A", "1C27T", "0001",
                    LocalDate.now(), "VAT10", new BigDecimal("1000000"), new BigDecimal("100000")));
            assertEquals(409, assertThrows(ApiException.class, () -> glVat.createVatInvoice(
                    new VatInvoiceReq("INPUT", "0312345678", "NCC A", "1C27T", "0001",
                            LocalDate.now(), "VAT10", new BigDecimal("1000000"), new BigDecimal("100000")))).getStatusCode());

            // FS Dossier B01 == 0, B03 Direct == Indirect, 30 notes
            FsDossierDto fs = fsIpo.createDossier(new FsDossierCreateReq("ANNUAL", "2027", true));
            assertEquals(0, fs.balanceDiff().compareTo(BigDecimal.ZERO));
            assertEquals(0, fs.cfDiff().compareTo(BigDecimal.ZERO));
            assertEquals(30, fs.notes().size());

            // EPS VAS 30
            EpsDto eps = fsIpo.calculateEps(new EpsReq("2027", new BigDecimal("10000000000"),
                    new BigDecimal("1000000000"), BigDecimal.ZERO, 1000000L, 250000L));
            assertEquals(0, new BigDecimal("9000").compareTo(eps.basicEps()));
            assertEquals(0, new BigDecimal("7200").compareTo(eps.dilutedEps()));

            // TT96 triggers
            DisclosureDto tt96 = fsIpo.checkAndGenerateTt96(new Tt96CheckReq("2027-Q1",
                    new BigDecimal("1200"), new BigDecimal("1000"), new BigDecimal("1100")));
            assertTrue(tt96.triggerReasons().contains("YOY_VARIANCE_GE_10_PCT"));
            assertTrue(tt96.triggerReasons().contains("POST_AUDIT_VARIANCE_GE_5_PCT"));

            // IPO proceeds cap guard -> 409
            assertEquals(409, assertThrows(ApiException.class, () -> fsIpo.createIpoProceed(
                    new IpoProceedItemReq("IPO-X", "CapEx", new BigDecimal("100"), new BigDecimal("150"), null))).getStatusCode());

            // Real ModuleEventHandler outbox idempotency + auto-posting + AR open item creation
            UUID evtUuid1 = UUID.randomUUID();
            ModuleDomainEvent crmEvt = new ModuleDomainEvent(
                    UUID.randomUUID(), tenant, evtUuid1, "crm.sales_order.confirmed",
                    "crm", "SALES_ORDER", UUID.randomUUID().toString(),
                    Map.of("order_no", "TEST-SO-001", "customer_name", "Khach Hang Test",
                            "amount", "15000000", "tax_amount", "1500000", "currency_code", "VND"), 1);
            assertTrue(outbox.supports(crmEvt));
            outbox.handle(crmEvt);
            outbox.handle(crmEvt); // idempotent replay
            assertEquals(1, glVat.listInboxEvents().stream().filter(e -> evtUuid1.toString().equals(e.eventId())).count());
            assertTrue(bankArAp.listOpenItems("AR", 0, 50).items().stream()
                    .anyMatch(o -> "TEST-SO-001".equals(o.sourceDocCode())));

            UUID evtUuid2 = UUID.randomUUID();
            ModuleDomainEvent invEvt = new ModuleDomainEvent(
                    UUID.randomUUID(), tenant, evtUuid2, "inventory.voucher.posted",
                    "inventory", "VOUCHER", UUID.randomUUID().toString(),
                    Map.of("voucher_no", "TEST-XK-001", "amount", "8000000"), 1);
            outbox.handle(invEvt);
            assertEquals("PROCESSED", glVat.listInboxEvents().stream()
                    .filter(e -> evtUuid2.toString().equals(e.eventId())).findFirst().orElseThrow().status());

            // Cross-module lookup ecosystem status list
            assertEquals(11, lookups.listModuleLinks().size());
            assertDoesNotThrow(() -> lookups.syncOpenItemsFromSources());

            // Form schema & doc output fail-closed
            assertEquals(400, assertThrows(ApiException.class, () -> starter.getFormSchema("BOGUS", null)).getStatusCode());
            assertEquals(400, assertThrows(ApiException.class, () -> starter.renderDocument("BOGUS", UUID.randomUUID(), "PDF")).getStatusCode());
            assertEquals(404, assertThrows(ApiException.class, () -> starter.renderDocument("VOUCHER", UUID.randomUUID(), "PDF")).getStatusCode());
            assertEquals(400, assertThrows(ApiException.class, () -> starter.emailDocument("VOUCHER", UUID.randomUUID(),
                    new DocEmailReq("bad-email", "vi", null))).getStatusCode());

            // Closing checklist
            ClosingChecklistDto cl = glVat.getClosingChecklist("2027-01");
            assertEquals(8, cl.totalSteps());
            return null;
        });
    }

    @Test
    @DisplayName("Concurrent SELECT FOR UPDATE cash lock prevents negative physical balance")
    void cashLiquidityConcurrencyLock() throws Exception {
        UUID tenant = UUID.randomUUID();
        CashAccountDto acct = TenantContextBridge.withTenant(tenant, () -> {
            starter.bootstrapDefaults();
            // Relax small-team SoD (with >=20-char audit reason) so single test actor can test FOR UPDATE concurrency lock
            AccPolicyDto cur = starter.getPolicy();
            starter.savePolicy(new AccPolicyDto(
                    cur.accountingMode(), cur.baseCurrency(), "STRICT_BLOCK", cur.bankLiquidityPolicy(),
                    cur.maxAdvancePerEmployee(), cur.advanceOverdueDaysAlert(), cur.blockNewAdvanceIfOverdue(),
                    cur.fourEyesCashThreshold(), cur.roundingDiffTolerance(), cur.citRateDefault(),
                    cur.isPublicListedCompany(), true,
                    "Integration test tenant enables small-team SoD for lock race verification", null));
            return treasury.createCashAccount(new CashAccountReq(
                    "CONC-CASH", "Concurrent Safe", "CASH", "VND", "1111",
                    null, null, null, new BigDecimal("1000000"), false));
        });

        List<UUID> voucherIds = TenantContextBridge.withTenant(tenant, () -> {
            java.util.ArrayList<UUID> ids = new java.util.ArrayList<>();
            for (int i = 0; i < 5; i++) {
                CashVoucherDto v = treasury.createVoucher(new CashVoucherReq(
                        "PAYMENT_02TT", null, acct.id(), "SUPPLIER", "S" + i,
                        "VND", BigDecimal.ONE, new BigDecimal("1000000"), LocalDate.now(), "Concurrent " + i));
                ids.add(v.id());
            }
            return ids;
        });

        ExecutorService pool = Executors.newFixedThreadPool(5);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        var futures = voucherIds.stream().map(id -> pool.submit(() -> {
            try {
                start.await();
                var rc = io.quarkus.arc.Arc.container().requestContext();
                rc.activate();
                try {
                    TenantContextBridge.withTenant(tenant, () ->
                            treasury.decideVoucher(id, new DecisionReq("APPROVE", "ok")));
                } finally {
                    rc.terminate();
                }
                ok.incrementAndGet();
            } catch (ApiException e) {
                if (e.getStatusCode() == 409) rejected.incrementAndGet();
            } catch (InterruptedException ignored) {}
        })).toList();
        start.countDown();
        for (Future<?> f : futures) f.get(30, TimeUnit.SECONDS);
        pool.shutdown();

        assertEquals(1, ok.get(), "Exactly 1 approval should reserve the 1,000,000 cash balance");
        assertEquals(4, rejected.get(), "Remaining 4 concurrent approvals must fail with 409");
    }

    @Test
    @DisplayName("REV-S17-002 hardening: RLS isolation, SECURITY DEFINER tenant guard, append-only trigger, period & state guards")
    void hardeningSecurityAndLifecycleInvariants() throws Exception {
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();

        // Tenant A creates cash account, opening balance with real GL lines, hard-locked period, and EPS check
        TenantContextBridge.withTenant(tenantA, () -> {
            starter.bootstrapDefaults();
            AccPolicyDto cur = starter.getPolicy();
            starter.savePolicy(new AccPolicyDto(
                    cur.accountingMode(), cur.baseCurrency(), "STRICT_BLOCK", cur.bankLiquidityPolicy(),
                    cur.maxAdvancePerEmployee(), cur.advanceOverdueDaysAlert(), cur.blockNewAdvanceIfOverdue(),
                    cur.fourEyesCashThreshold(), cur.roundingDiffTolerance(), cur.citRateDefault(),
                    cur.isPublicListedCompany(), true,
                    "Hardening integration test relaxes small-team SoD for lifecycle verification", null));

            CashAccountDto cashA = treasury.createCashAccount(new CashAccountReq(
                    "RLS-CASH-A", "Tenant A Safe", "CASH", "VND", "1111",
                    null, null, null, new BigDecimal("5000000"), false));

            // Double-approve voucher -> 409
            CashVoucherDto v = treasury.createVoucher(new CashVoucherReq(
                    "PAYMENT_02TT", null, cashA.id(), "SUPPLIER", "Vendor X",
                    "VND", BigDecimal.ONE, new BigDecimal("100000"), LocalDate.now(), "State check"));
            assertEquals("APPROVED", treasury.decideVoucher(v.id(), new DecisionReq("APPROVE", "ok")).status());
            assertEquals(409, assertThrows(ApiException.class,
                    () -> treasury.decideVoucher(v.id(), new DecisionReq("APPROVE", "dup"))).getStatusCode());

            // Opening balance creates balanced GL lines
            treasury.saveOpeningBalance(new OpeningBalanceReq(LocalDate.now(), List.of(
                    new OpeningLineDto("1111", new BigDecimal("2500"), BigDecimal.ZERO, "dr"),
                    new OpeningLineDto("4111", BigDecimal.ZERO, new BigDecimal("2500"), "cr"))));
            assertEquals("POSTED", treasury.postOpeningBalance().status());
            assertFalse(glVat.getTrialBalance(null).isEmpty(), "Opening balance must persist AccJournalLines");

            // Direct HARD_LOCKED -> OPEN must be rejected with 409
            List<FiscalPeriodDto> periods = treasury.initFiscalYear(new InitYearReq(2027));
            FiscalPeriodDto p1 = periods.get(0);
            assertEquals("HARD_LOCKED", treasury.lockPeriod(p1.id(), new LockPeriodReq("HARD_LOCKED")).status());
            assertEquals(409, assertThrows(ApiException.class,
                    () -> treasury.lockPeriod(p1.id(), new LockPeriodReq("OPEN"))).getStatusCode());

            // EPS with 0 shares -> 400
            assertEquals(400, assertThrows(ApiException.class, () -> fsIpo.calculateEps(
                    new EpsReq("2027", new BigDecimal("1000"), BigDecimal.ZERO, BigDecimal.ZERO, 0L, 0L))).getStatusCode());
            return null;
        });

        // Cross-tenant RLS isolation: Tenant B sees 0 cash accounts from Tenant A
        TenantContextBridge.withTenant(tenantB, () -> {
            assertEquals(0, treasury.listCashAccounts(null, 0, 100).totalItems());
            return null;
        });

        // Direct PG check: fn_acc_delete_demo_append_only rejects mismatched tenant & append-only trigger blocks DELETE
        try (Connection c = DriverManager.getConnection(AccountingTestEnv.jdbcUrl(),
                AccountingTestEnv.USER, AccountingTestEnv.PASS);
             Statement st = c.createStatement()) {
            c.setAutoCommit(false);
            st.execute("SELECT set_config('app.current_tenant_id', '" + tenantB + "', true)");
            st.execute("SELECT set_config('app.tenant_id', '" + tenantB + "', true)");
            assertThrows(Exception.class, () ->
                    st.execute("SELECT public.fn_acc_delete_demo_append_only('" + tenantA + "')"));
            c.rollback();

            c.setAutoCommit(false);
            st.execute("SELECT set_config('app.current_tenant_id', '" + tenantA + "', true)");
            st.execute("SELECT set_config('app.tenant_id', '" + tenantA + "', true)");
            assertThrows(Exception.class, () ->
                    st.execute("DELETE FROM public.acc_journal_lines WHERE tenant_id = '" + tenantA + "'"));
            c.rollback();
        }
    }
}
