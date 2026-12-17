import { localDate, type Task } from "@/store/taskModel";
import { createTaskMenuMock } from "./taskMenu";

// 仅用于本地演示，组内任务的权限取决于分配关系。
export function createTaskSnapshot(username: string, today: string) {
  // 避免演示时间晚于用户实际操作。
  const sampleTime = (time: string) =>
    Math.min(Date.now() - 60000, new Date(today + "T" + time).getTime());
  const categories = [
    { id: "language", title: "语言学习" },
    { id: "coding", title: "编程学习" },
    { id: "thesis", title: "毕业设计" }
  ];
  const tasks: Task[] = [
    {
      id: "lesson",
      categoryId: "language",
      title: "新概念英语 Lesson 35",
      listId: "list-english",
      tags: ["tag-english", "tag-course"],
      due: today,
      time: "18:00",
      description: "完成本课学习与巩固练习",
      steps: [
        "观看课程视频",
        "记忆课后单词",
        "学习课文与语法",
        "完成课后练习",
        "课文默写与复习"
      ].map((title, index) => ({
        id: "lesson-" + index,
        title,
        done: index < 3
      })),
      history: [{ at: sampleTime("14:32"), from: 40, to: 60 }],
      comments: [
        {
          at: sampleTime("15:20"),
          name: "文富",
          avatar: "/mock/studyflow-avatar.png",
          content: "已完成课文学习，接下来巩固练习。"
        }
      ],
      manual: 0
    },
    {
      id: "spring",
      categoryId: "coding",
      description: "学习 Spring Boot 项目结构与基础配置",
      time: "20:00",
      title: "Spring Boot 基础学习",
      listId: "list-java",
      tags: ["tag-course"],
      due: today,
      steps: [],
      history: [],
      comments: [],
      manual: 25
    },
    {
      id: "paper",
      categoryId: "thesis",
      description: "梳理系统模块与整体架构",
      title: "毕业设计总体架构",
      listId: "list-paper",
      tags: ["tag-paper"],
      due: localDate(today, 6),
      steps: [],
      history: [],
      comments: [],
      manual: 40
    },
    {
      id: "words",
      categoryId: "language",
      description: "复习本周学习的英语二词汇",
      title: "复习英语二词汇",
      listId: "list-english",
      tags: ["tag-english"],
      due: localDate(today, -1),
      steps: [],
      history: [],
      comments: [],
      manual: 100
    }
  ];
  tasks.push({
    id: "reading",
    categoryId: "language",
    title: "英语二阅读训练",
    listId: "list-english",
    tags: ["tag-english"],
    due: localDate(today, 1),
    steps: [],
    history: [],
    comments: [],
    manual: 0
  });
  tasks.push(
    {
      id: "materials",
      title: "待整理的学习资料",
      listId: "inbox",
      tags: [],
      steps: [],
      history: [],
      comments: [],
      manual: 0
    },
    {
      id: "assigned-reading",
      title: "Lesson 35 课后练习",
      group: { name: "英语学习小组", assignedToMe: true },
      listId: "",
      tags: [],
      due: localDate(today, 7),
      time: "19:00",
      steps: [],
      history: [],
      comments: [],
      manual: 60
    }
  );
  tasks.push({
    id: "old-plan",
    title: "旧版学习计划",
    listId: "list-paper",
    tags: ["tag-paper"],
    due: localDate(today, -2),
    trashed: true,
    steps: [],
    history: [],
    comments: [],
    manual: 0
  });
  if (username === "leader")
    tasks.push(
      {
        id: "assigned-design",
        title: "整理小组设计方案",
        group: { name: "毕业设计小组", assignedToMe: true },
        listId: "",
        tags: [],
        due: today,
        steps: [],
        history: [],
        comments: [],
        manual: 30
      },
      {
        id: "public-notes",
        title: "汇总小组讨论记录",
        group: { name: "毕业设计小组", assignedToMe: false },
        listId: "",
        tags: [],
        due: today,
        steps: [],
        history: [],
        comments: [],
        manual: 0
      }
    );
  const menu = createTaskMenuMock();
  for (const section of menu.sections) {
    for (const item of section.items)
      item.created = localDate(today, section.id === "lists" ? -16 : -15);
  }
  return { tasks, categories, menu };
}
