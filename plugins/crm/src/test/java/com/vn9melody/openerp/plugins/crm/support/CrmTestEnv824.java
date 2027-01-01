package com.vn9melody.openerp.plugins.crm.support;

/**
 * Dedicated TASK-824 / BUG-815 CRM integration test harness on real
 * PostgreSQL 16 + Redis: database {@code openerp_test_s15_824_crm} and Redis
 * DB index {@code /13}. It never resets or touches the shared CRM test
 * databases/Redis indexes. Credentials come from env/.env via
 * {@link CrmTestEnv} and are never logged.
 *
 * <p>The database and Redis index can be overridden for an isolated run via
 * {@code -Dcrm.test.db} / {@code -Dcrm.test.redis.index}.</p>
 */
public class CrmTestEnv824 extends CrmTestEnv {

    public static final String DB_NAME = "openerp_test_s15_824_crm";
    public static final String REDIS_INDEX = "13";

    @Override
    protected String resolveDbName() {
        return System.getProperty("crm.test.db", DB_NAME);
    }

    @Override
    protected String resolveRedisIndex() {
        return System.getProperty("crm.test.redis.index", REDIS_INDEX);
    }
}
