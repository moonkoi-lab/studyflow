import { localDate, type Task } from "@/store/taskModel";
export interface Group {
  id: string;
  name: string;
  description: string;
  enabled: boolean;
  code: string;
  leader: string;
  members: string[];
}
import { reactive } from "vue";
export const people = reactive(
  import.meta.env.DEV
    ? [
        ["leader", "演示组长"],
        ["common", "演示学习者"],
        ["admin", "小铭"],
        ["lin", "小林"],
        ["chen", "小陈"],
        ["zhou", "小周"],
        ["wang01", "小王"],
        ["zhao02", "小赵"],
        ["li03", "小李"]
      ].map(([id, name]) => ({
        id,
        name,
        role: (id === "admin" ? "ADMIN" : "LEARNER") as "ADMIN" | "LEARNER",
        enabled: true,
        joined: id === "admin" ? "2026-12-01" : "2026-12-03",
        avatar: ["common", "leader", "admin"].includes(id)
          ? "/mock/studyflow-avatar.png"
          : ""
      }))
    : []
);
export function createGroupSample(today: string) {
  const groups: Group[] = [
    {
      id: "english",
      name: "英语学习小组",
      description: "英语阅读与词汇练习",
      enabled: true,
      code: "SF8K2M",
      leader: "leader",
      members: ["leader", "common", "lin", "chen", "zhou", "li03"]
    },
    {
      id: "java",
      name: "Java 学习小组",
      description: "Java 基础与项目实践",
      enabled: true,
      code: "JV6P3A",
      leader: "common",
      members: ["common", "leader", "chen", "lin"]
    },
    {
      id: "paper",
      name: "毕业设计小组",
      description: "毕业设计与论文",
      enabled: true,
      code: "BY9K7M",
      leader: "lin",
      members: ["lin", "zhou"]
    }
  ];
  function sample(
    id: string,
    title: string,
    group: string,
    assignee: string,
    manual: number,
    days: number
  ): Task {
    return {
      id,
      title,
      group: { id: group, assignee },
      listId: "",
      tags: [],
      due: localDate(today, days),
      steps: [],
      history: [],
      comments: [],
      manual
    };
  }
  return {
    groups,
    tasks: [
      sample(
        "assigned-reading",
        "Lesson 35 课后练习",
        "english",
        "common",
        60,
        7
      ),
      sample("english-read", "英语二阅读训练", "english", "lin", 40, 2),
      sample("words-week", "核心词汇周复习", "english", "chen", 100, 3),
      sample("assigned-design", "整理小组设计方案", "java", "leader", 30, 0),
      sample("public-notes", "汇总小组讨论记录", "java", "chen", 0, 0),
      sample("design", "绘制设计图", "paper", "lin", 0, 1)
    ]
  };
}
