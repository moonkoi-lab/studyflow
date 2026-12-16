import type { TaskMenuData } from "@/components/TaskMenu/types";
/** 前端展示数据，不是正式 API 或数据库契约。 */
export function createTaskMenuMock(): TaskMenuData {
  return {
    shortcuts: [
      ["all", "所有", "folder", 24],
      ["today", "今天", "calendar", 5],
      ["tomorrow", "明天", "sunrise", 3],
      ["week", "最近7天", "calendar", 12],
      ["assigned", "分配给我", "user", 4],
      ["inbox", "收集箱", "folder", 2],
      ["summary", "摘要", "tickets", 0]
    ].map(([id, title, icon, count]) => ({
      id: String(id),
      title: String(title),
      icon: String(icon),
      count: Number(count)
    })),
    sections: [
      {
        id: "lists",
        title: "清单",
        description: "用清单来分类收集、组织和管理学习任务",
        items: [
          {
            id: "list-english",
            title: "英语二备考",
            icon: "folder",
            count: 12,
            color: "#2372F7"
          },
          {
            id: "list-java",
            title: "Java 后端学习",
            icon: "folder",
            count: 8,
            color: "#FFB800"
          },
          {
            id: "list-paper",
            title: "学位论文",
            icon: "folder",
            count: 4,
            color: "#27916B"
          }
        ]
      },
      {
        id: "filters",
        title: "过滤器",
        description: "根据清单、日期、优先级、标签筛选任务",
        items: []
      },
      {
        id: "tags",
        title: "标签",
        description: "使用标签快速组织不同类型的学习任务",
        items: [
          { id: "tag-english", title: "# 英语", count: 10 },
          { id: "tag-course", title: "# 课程", count: 8 },
          { id: "tag-paper", title: "# 论文", count: 5 }
        ]
      }
    ],
    archive: [
      { id: "completed", title: "已完成", icon: "finished", count: 16 },
      { id: "trash", title: "垃圾桶", icon: "delete", count: 2 }
    ]
  };
}
