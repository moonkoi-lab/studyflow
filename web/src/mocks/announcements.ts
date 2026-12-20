import { ref } from "vue";

export interface Announcement {
  id: string;
  title: string;
  body: string;
  publisher: string;
  publisherId?: string;
  publishedAt: string;
  updatedAt?: string;
  status: "published" | "draft" | "withdrawn";
  recipients?: string[];
}

// 仅供前端演示，未指定受众的公告对登录用户开放。
export const announcements = ref<Announcement[]>([
  {
    id: "groups",
    title: "小组协作功能使用说明",
    publishedAt: "2026-12-09T09:00:00+08:00",
    publisher: "系统管理员",
    status: "published",
    body: "在「小组协作」中，你可以创建学习小组，或输入邀请码加入已有小组。\n组长可以分配学习任务。请在「分配给我」中查看本人负责的任务，记录学习进度并参与评论。"
  },
  {
    id: "welcome",
    title: "欢迎使用学序",
    publishedAt: "2026-12-10T09:00:00+08:00",
    publisher: "系统管理员",
    status: "published",
    body: "你可以建立学习任务、拆解子项、查看进度，并加入学习小组。"
  },
  {
    id: "draft",
    title: "功能更新草稿",
    publishedAt: "",
    publisher: "系统管理员",
    status: "draft",
    body: "待发布"
  },
  {
    id: "withdrawn",
    title: "已撤回的维护通知",
    publishedAt: "2026-12-08T09:00:00+08:00",
    publisher: "系统管理员",
    status: "withdrawn",
    body: "已撤回"
  }
]);
export function initialReads() {
  return new Map<string, Set<string>>([["leader", new Set(["groups"])]]);
}
