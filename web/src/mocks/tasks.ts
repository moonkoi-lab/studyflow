// 暂供开发环境的管理后台演示，独立于学习者真实类别查询。
export const createCategories = () =>
  [
    { id: "language", title: "语言学习" },
    { id: "coding", title: "编程学习" },
    { id: "thesis", title: "毕业设计" }
  ].map((c, i) => ({
    ...c,
    enabled: true,
    description: [
      "英语、日语等语言课程",
      "计算机编程与项目实践",
      "毕业设计与论文撰写"
    ][i]
  }));
