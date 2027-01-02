package com.vn9melody.openerp.plugins.accounting.resource;

import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.accounting.dto.AccountingDtos.*;
import com.vn9melody.openerp.plugins.accounting.service.AccountingBankAndArApService;
import com.vn9melody.openerp.plugins.accounting.service.AccountingFsAndIpoService;
import com.vn9melody.openerp.plugins.accounting.service.AccountingGlAssetVatClosingService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Response;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Same-origin UTF-8 BOM CSV exports designed to open directly inside
 * {@code office-webapp} spreadsheet viewer via {@code openOfficeTarget}.
 */
@Blocking
@Path("/api/v1/accounting/exports")
public class AccountingExportResource {

    private static final String CSV_MEDIA = "text/csv; charset=utf-8";
    private static final String UTF8_BOM = "\uFEFF";

    @Inject AccountingBankAndArApService bankArAp;
    @Inject AccountingGlAssetVatClosingService glTax;
    @Inject AccountingFsAndIpoService fsIpo;

    @GET @Path("/payment-runs/{id}/bank.csv")
    @Produces(CSV_MEDIA)
    @RequirePermission("accounting:paymentrun:read")
    public Response exportPaymentRunCsv(@PathParam("id") UUID id) {
        BankExportDto dto = bankArAp.exportPaymentRun(id);
        String body = UTF8_BOM + (dto.csvContent() == null ? "Supplier,Amount,Reference\n" : dto.csvContent());
        return csvResponse(safeName(dto.runCode()) + ".csv", body);
    }

    @GET @Path("/trial-balance.csv")
    @Produces(CSV_MEDIA)
    @RequirePermission("accounting:gl:read")
    public Response exportTrialBalanceCsv(@QueryParam("period_key") String periodKey) {
        var rows = glTax.getTrialBalance(periodKey);
        StringBuilder sb = new StringBuilder(UTF8_BOM);
        sb.append("Account Code,Account Name,Debit Sum,Credit Sum,Ending Debit,Ending Credit\n");
        for (TrialBalanceRowDto r : rows) {
            sb.append(csv(r.accountCode())).append(',')
              .append(csv(r.accountName())).append(',')
              .append(num(r.debitSum())).append(',')
              .append(num(r.creditSum())).append(',')
              .append(num(r.endingDebit())).append(',')
              .append(num(r.endingCredit())).append('\n');
        }
        String suffix = periodKey == null || periodKey.isBlank() ? "all" : safeName(periodKey);
        return csvResponse("trial-balance-" + suffix + ".csv", sb.toString());
    }

    @GET @Path("/pnl.csv")
    @Produces(CSV_MEDIA)
    @RequirePermission("accounting:gl:read")
    public Response exportPnlCsv(@QueryParam("period_key") String periodKey) {
        PnlReportDto pnl = glTax.getPnl(periodKey);
        StringBuilder sb = new StringBuilder(UTF8_BOM);
        sb.append("Metric,Amount\n");
        sb.append("Period,").append(csv(pnl.periodKey())).append('\n');
        sb.append("Revenue (511),").append(num(pnl.revenue())).append('\n');
        sb.append("Cost of Goods Sold (632),").append(num(pnl.cogs())).append('\n');
        sb.append("Gross Profit,").append(num(pnl.grossProfit())).append('\n');
        sb.append("Operating Expense (642),").append(num(pnl.operatingExpense())).append('\n');
        sb.append("Financial Net,").append(num(pnl.financialNet())).append('\n');
        sb.append("Profit Before Tax,").append(num(pnl.profitBeforeTax())).append('\n');
        sb.append("CIT Expense,").append(num(pnl.citExpense())).append('\n');
        sb.append("Net Profit,").append(num(pnl.netProfit())).append('\n');
        String suffix = pnl.periodKey() == null ? "all" : safeName(pnl.periodKey());
        return csvResponse("pnl-" + suffix + ".csv", sb.toString());
    }

    @GET @Path("/ar-ap-aging.csv")
    @Produces(CSV_MEDIA)
    @RequirePermission("accounting:arap:read")
    public Response exportAgingCsv(@QueryParam("item_type") String itemType) {
        String mode = itemType == null || itemType.isBlank() ? "AR" : itemType.trim().toUpperCase();
        java.util.List<OpenItemDto> items = new java.util.ArrayList<>();
        int p = 0;
        while (true) {
            var page = bankArAp.listOpenItems(mode, p, 200);
            items.addAll(page.items());
            if (page.items().isEmpty() || (long) (p + 1) * 200 >= page.totalItems()) break;
            p++;
        }
        StringBuilder sb = new StringBuilder(UTF8_BOM);
        sb.append("Type,Source Module,Doc Code,Partner,Tax Code,Currency,Original Amount,Open Amount,Issue Date,Due Date,Aging Bucket,Status\n");
        for (OpenItemDto o : items) {
            sb.append(csv(o.itemType())).append(',')
              .append(csv(o.sourceModule())).append(',')
              .append(csv(o.sourceDocCode())).append(',')
              .append(csv(o.partnerName())).append(',')
              .append(csv(o.partnerTaxCode())).append(',')
              .append(csv(o.currencyCode())).append(',')
              .append(num(o.originalAmount())).append(',')
              .append(num(o.openAmount())).append(',')
              .append(csv(o.issueDate() == null ? "" : o.issueDate().toString())).append(',')
              .append(csv(o.dueDate() == null ? "" : o.dueDate().toString())).append(',')
              .append(csv(o.agingBucket())).append(',')
              .append(csv(o.status())).append('\n');
        }
        return csvResponse("aging-" + safeName(mode) + ".csv", sb.toString());
    }

    @GET @Path("/vat-register.csv")
    @Produces(CSV_MEDIA)
    @RequirePermission("accounting:vat:read")
    public Response exportVatCsv(@QueryParam("period_key") String periodKey) {
        java.util.List<VatInvoiceDto> items = new java.util.ArrayList<>();
        int p = 0;
        while (true) {
            var page = glTax.listVatInvoices(p, 200);
            items.addAll(page.items());
            if (page.items().isEmpty() || (long) (p + 1) * 200 >= page.totalItems()) break;
            p++;
        }
        StringBuilder sb = new StringBuilder(UTF8_BOM);
        sb.append("Direction,Period,Series,Number,Date,Partner Tax Code,Partner Name,Tax Code,Amount Before Tax,VAT Amount\n");
        for (VatInvoiceDto v : items) {
            if (periodKey != null && !periodKey.isBlank() && !periodKey.equals(v.periodKey())) continue;
            sb.append(csv(v.direction())).append(',')
              .append(csv(v.periodKey())).append(',')
              .append(csv(v.invoiceSeries())).append(',')
              .append(csv(v.invoiceNumber())).append(',')
              .append(csv(v.invoiceDate() == null ? "" : v.invoiceDate().toString())).append(',')
              .append(csv(v.partnerTaxCode())).append(',')
              .append(csv(v.partnerName())).append(',')
              .append(csv(v.taxCode())).append(',')
              .append(num(v.amountBeforeTax())).append(',')
              .append(num(v.vatAmount())).append('\n');
        }
        String suffix = periodKey == null || periodKey.isBlank() ? "all" : safeName(periodKey);
        return csvResponse("vat-register-" + suffix + ".csv", sb.toString());
    }

    @GET @Path("/fs-dossier/{id}.csv")
    @Produces(CSV_MEDIA)
    @RequirePermission("accounting:fs:read")
    public Response exportFsDossierCsv(@PathParam("id") UUID id) {
        FsDossierDto d = fsIpo.getDossier(id);
        StringBuilder sb = new StringBuilder(UTF8_BOM);
        sb.append("Section,Code,Label,Value\n");
        sb.append("DOSSIER,CODE,Dossier Code,").append(csv(d.dossierCode())).append('\n');
        sb.append("DOSSIER,PERIOD,Period,").append(csv(d.periodKey())).append('\n');
        sb.append("DOSSIER,STATUS,Status,").append(csv(d.status())).append('\n');
        sb.append("DOSSIER,BALANCE_DIFF,Balance Diff,").append(num(d.balanceDiff())).append('\n');
        sb.append("DOSSIER,CF_DIFF,Cashflow Diff,").append(num(d.cfDiff())).append('\n');
        if (d.notes() != null) {
            for (FsNoteDto n : d.notes()) {
                sb.append("B09_NOTE,").append(csv(n.noteCode())).append(',')
                  .append(csv(n.title())).append(',')
                  .append(csv(n.narrativeText())).append('\n');
            }
        }
        return csvResponse(safeName(d.dossierCode()) + ".csv", sb.toString());
    }

    private static Response csvResponse(String fileName, String body) {
        return Response.ok(body.getBytes(StandardCharsets.UTF_8))
                .header("Content-Type", CSV_MEDIA)
                .header("Content-Disposition", "inline; filename=\"" + fileName + "\"")
                .header("Cache-Control", "no-store")
                .build();
    }

    private static String safeName(String raw) {
        if (raw == null || raw.isBlank()) return "report";
        return raw.replaceAll("[^A-Za-z0-9._-]+", "-");
    }

    private static String num(BigDecimal v) {
        return v == null ? "0" : v.toPlainString();
    }

    private static String csv(String raw) {
        String s = raw == null ? "" : raw;
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
