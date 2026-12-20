SET @hoj_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='judge' AND column_name='heuristic_score'
), 'SELECT 1', 'ALTER TABLE judge ADD COLUMN heuristic_score DECIMAL(14,4) NULL COMMENT ''启发式得分''');
PREPARE hoj_stmt FROM @hoj_ddl;
EXECUTE hoj_stmt;
DEALLOCATE PREPARE hoj_stmt;

SET @hoj_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='judge_case' AND column_name='heuristic_score'
), 'SELECT 1', 'ALTER TABLE judge_case ADD COLUMN heuristic_score DECIMAL(14,4) NULL COMMENT ''启发式得分''');
PREPARE hoj_stmt FROM @hoj_ddl;
EXECUTE hoj_stmt;
DEALLOCATE PREPARE hoj_stmt;
