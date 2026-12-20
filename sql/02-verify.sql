-- 只读检查。预期为 14 张表、116 列、14 个主键、21 个外键、8 个唯一约束、30 个检查约束。
SELECT COUNT(*) AS table_count FROM information_schema.tables
WHERE table_schema = 'studyflow_test' AND table_type = 'BASE TABLE';

SELECT COUNT(*) AS column_count FROM information_schema.columns
WHERE table_schema = 'studyflow_test';

SELECT constraint_type, COUNT(*) AS total FROM information_schema.table_constraints
WHERE table_schema = 'studyflow_test' GROUP BY constraint_type;

-- 对照 docs/DATABASE.md，复合索引按实际列顺序展示，兼容类别名称函数索引。
SELECT table_name, index_name, non_unique,
       GROUP_CONCAT(COALESCE(column_name, expression) ORDER BY seq_in_index) AS index_columns
FROM information_schema.statistics
WHERE table_schema = 'studyflow_test'
GROUP BY table_name, index_name, non_unique ORDER BY table_name, index_name;

SELECT table_name, column_name, referenced_table_name, referenced_column_name
FROM information_schema.key_column_usage
WHERE table_schema = 'studyflow_test' AND referenced_table_name IS NOT NULL
ORDER BY table_name, column_name;
