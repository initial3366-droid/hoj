-- Existing challenges keep unrestricted submission until scheduled.
SET @hoj_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='problem' AND column_name='heuristic_intro'
), 'SELECT 1', 'ALTER TABLE problem ADD COLUMN heuristic_intro longtext NULL COMMENT ''启发式评测介绍''');
PREPARE hoj_stmt FROM @hoj_ddl;
EXECUTE hoj_stmt;
DEALLOCATE PREPARE hoj_stmt;

SET @hoj_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='problem' AND column_name='heuristic_start_time'
), 'SELECT 1', 'ALTER TABLE problem ADD COLUMN heuristic_start_time datetime NULL COMMENT ''启发式评测开始时间''');
PREPARE hoj_stmt FROM @hoj_ddl;
EXECUTE hoj_stmt;
DEALLOCATE PREPARE hoj_stmt;

SET @hoj_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='problem' AND column_name='heuristic_end_time'
), 'SELECT 1', 'ALTER TABLE problem ADD COLUMN heuristic_end_time datetime NULL COMMENT ''启发式评测结束时间''');
PREPARE hoj_stmt FROM @hoj_ddl;
EXECUTE hoj_stmt;
DEALLOCATE PREPARE hoj_stmt;
