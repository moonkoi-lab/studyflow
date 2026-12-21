-- 仅用于已授权的本地测试库。按类别唯一索引判断，已存在的名称、说明及停用状态原样保留。
INSERT INTO studyflow_test.task_category (name)
SELECT seed.title FROM (
  SELECT '语言学习' AS title UNION ALL SELECT '编程学习' UNION ALL SELECT '毕业设计'
) AS seed WHERE NOT EXISTS (
  SELECT 1 FROM studyflow_test.task_category c
  WHERE LOWER(c.name) = LOWER(CONVERT(seed.title USING utf8mb4) COLLATE utf8mb4_0900_bin)
);
