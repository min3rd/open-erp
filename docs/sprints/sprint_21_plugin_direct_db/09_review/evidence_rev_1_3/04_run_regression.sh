#!/usr/bin/env bash
# REV-S21-001 1.3 - minimum regression of groups that PASSed in 1.1/1.2.
# Reuses the reviewer's 1.2 regression harness with prefix translated
# s21r3_ -> s21r4_ and DB s21_review_r3 -> s21_review_r4.
# Runs against the baseline setup created by 03_run_m07_regression.sh.
set -u
C=openerp-postgres-primary
E="D:/Projects/open-erp/docs/sprints/sprint_21_plugin_direct_db/09_review"
DB=s21_review_r4
sed -e 's/s21_review_r3/s21_review_r4/g' -e 's/s21r3_/s21r4_/g' -e 's/s21r3-/s21r4-/g' -e 's/pol_r3_/pol_r4_/g' \
  "$E/evidence_rev_1_2/04_regression.sh" > /tmp/s21r4_regression.sh
echo "===== Regression harness (72 checks) ====="
bash /tmp/s21r4_regression.sh
RC=$?
echo "REGRESSION_HARNESS_RC=$RC"
