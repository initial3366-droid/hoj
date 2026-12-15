-- Enable the GCC 14 compiler on every active JudgeServer before applying this migration.
START TRANSACTION;

INSERT INTO `language` (`content_type`, `description`, `name`, `compile_command`, `template`, `code_template`, `is_spj`, `oj`, `seq`)
SELECT source.content_type, 'G++ 14.4.0', formats.new_name,
       CONCAT('/usr/local/hoj-gcc14/bin/hoj-g++ -DONLINE_JUDGE ', formats.flags,
              '-w -fmax-errors=1 -std=c++23 -static-libstdc++ -static-libgcc {src_path} -lm -o {exe_path}'),
       source.template, source.code_template, 0, 'ME', source.seq
FROM (
    SELECT 'C++ 20' AS old_name, 'C++23' AS new_name, '' AS flags
    UNION ALL SELECT 'C++ 20 With O2', 'C++23 With O2', '-O2 '
) formats
JOIN `language` source ON source.name = formats.old_name AND source.oj = 'ME'
LEFT JOIN `language` existing ON existing.name = formats.new_name AND existing.oj = 'ME'
WHERE existing.id IS NULL;

-- Preserve each problem's existing distinction between optimized and unoptimized C++ modes.
INSERT INTO `problem_language` (`pid`, `lid`)
SELECT DISTINCT selected.pid, newer.id
FROM `problem_language` selected
JOIN `language` older ON older.id = selected.lid AND older.oj = 'ME'
JOIN `language` newer ON newer.oj = 'ME' AND newer.name = CASE older.name
    WHEN 'C++ 20' THEN 'C++23'
    WHEN 'C++ 20 With O2' THEN 'C++23 With O2'
END
JOIN `problem` p ON p.id = selected.pid AND p.is_remote = 0
LEFT JOIN `problem_language` existing ON existing.pid = selected.pid AND existing.lid = newer.id
WHERE existing.id IS NULL;

COMMIT;
