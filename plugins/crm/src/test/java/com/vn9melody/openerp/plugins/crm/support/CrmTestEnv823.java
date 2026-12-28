package com.vn9melody.openerp.plugins.crm.support;

/**
 * Dedicated TASK-823 / BUG-841 integration test harness on real PostgreSQL 16 +
 * Redis: database {@code openerp_test_s14_823_crm} and Redis DB index
 * {@code /14}. It never resets or touches the TASK-808/809/818/820, QA, Dev or
 * Sprint 13 databases, volumes or Redis indexes. Credentials come from
 * env/.env via {@link CrmTestEnv} and are never logged.
 *
 * <p>Like {@link CrmTestEnv}, the database and Redis index can be overridden
 * for an isolated test run via {@code -Dcrm.test.db} / {@code
 * -Dcrm.test.redis.index}; without those properties the defaults stay
 * {@code openerp_test_s14_823_crm} / {@code /14}.</p>
 */
public class CrmTestEnv823 extends CrmTestEnv {

    public static final String DB_NAME = "openerp_test_s14_823_crm";
    public static final String REDIS_INDEX = "14";

    @Override
    protected String resolveDbName() {
        return System.getProperty("crm.test.db", DB_NAME);
    }

    @Override
    protected String resolveRedisIndex() {
        return System.getProperty("crm.test.redis.index", REDIS_INDEX);
    }
}
