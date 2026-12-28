package com.vn9melody.openerp.plugins.crm.support;

/**
 * Dedicated TASK-820 integration test harness on real PostgreSQL 16 + Redis:
 * database {@code openerp_test_s14_820_crm} and Redis DB index {@code /12}.
 * It never resets or touches the shared databases/Redis indexes used by QA,
 * TASK-808/809/817/818 or Sprint 13. Credentials come from env/.env via
 * {@link CrmTestEnv} and are never logged.
 *
 * <p>Like {@link CrmTestEnv}, the database and Redis index can be overridden
 * for an isolated test run via {@code -Dcrm.test.db} / {@code
 * -Dcrm.test.redis.index}; without those properties the defaults stay
 * {@code openerp_test_s14_820_crm} / {@code /12}.</p>
 */
public class CrmTestEnv820 extends CrmTestEnv {

    public static final String DB_NAME = "openerp_test_s14_820_crm";
    public static final String REDIS_INDEX = "12";

    @Override
    protected String resolveDbName() {
        return System.getProperty("crm.test.db", DB_NAME);
    }

    @Override
    protected String resolveRedisIndex() {
        return System.getProperty("crm.test.redis.index", REDIS_INDEX);
    }
}
