-- rollback: ledger/balance/reservation/period/AVCO (never drop ledger with data)
DROP TABLE IF EXISTS avco_cost_history CASCADE;
DROP TABLE IF EXISTS period_locks CASCADE;
DROP TABLE IF EXISTS stock_reservations CASCADE;
DROP TABLE IF EXISTS stock_balances CASCADE;
DROP TABLE IF EXISTS stock_ledger_entries CASCADE;
