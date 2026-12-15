-- MySQL 8. No data changes. Skip existing keys on repeat runs.

SET @hoj_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.statistics
    WHERE table_schema=DATABASE() AND table_name='judge' AND index_name='idx_judge_feed'
), 'SELECT 1', 'ALTER TABLE judge ADD INDEX idx_judge_feed (cid, cpid, gid, submit_time, submit_id), ALGORITHM=INPLACE, LOCK=NONE');
PREPARE hoj_stmt FROM @hoj_ddl;
EXECUTE hoj_stmt;
DEALLOCATE PREPARE hoj_stmt;

SET @hoj_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.statistics
    WHERE table_schema=DATABASE() AND table_name='judge' AND index_name='idx_judge_daily'
), 'SELECT 1', 'ALTER TABLE judge ADD INDEX idx_judge_daily (gmt_create, status), ALGORITHM=INPLACE, LOCK=NONE');
PREPARE hoj_stmt FROM @hoj_ddl;
EXECUTE hoj_stmt;
DEALLOCATE PREPARE hoj_stmt;

SET @hoj_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.statistics
    WHERE table_schema=DATABASE() AND table_name='user_acproblem' AND index_name='idx_ac_recent'
), 'SELECT 1', 'ALTER TABLE user_acproblem ADD INDEX idx_ac_recent (gmt_create, uid, pid), ALGORITHM=INPLACE, LOCK=NONE');
PREPARE hoj_stmt FROM @hoj_ddl;
EXECUTE hoj_stmt;
DEALLOCATE PREPARE hoj_stmt;
