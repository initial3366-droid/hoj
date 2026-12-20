-- MySQL 8. Apply before upgrading the API and JudgeServer.
SET @hoj_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='problem' AND column_name='is_heuristic'
), 'SELECT 1', 'ALTER TABLE problem ADD COLUMN is_heuristic TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''启发式评测专区''');
PREPARE hoj_stmt FROM @hoj_ddl;
EXECUTE hoj_stmt;
DEALLOCATE PREPARE hoj_stmt;
