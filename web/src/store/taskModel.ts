import { useUserStore } from "./modules/user";
import dayjs from "dayjs";

export interface Subtask {
  id: string;
  title: string;
  done: boolean;
}
export interface ProgressRecord {
  at: number;
  from: number;
  to: number;
  note?: string;
}
export interface TaskComment {
  authorId?: string;
  at: number;
  name: string;
  avatar: string;
  content: string;
}
export interface Task {
  version?: number;
  completedAt?: number;
  id: string;
  title: string;
  categoryId?: string;
  listId: string;
  tags: string[];
  due?: string;
  group?: {
    id: string;
    assignee: string;
    name?: string;
    assigneeName?: string;
    frozen?: boolean;
  };
  // 有子项时只用子项计算进度，否则使用手动百分比。
  time?: string;
  description?: string;
  progressNote?: string;
  history: ProgressRecord[];
  comments: TaskComment[];
  steps: Subtask[];
  manual: number;
  beforeCompletion?: { unfinished: string[]; manual: number };
  trashed?: boolean;
}

export interface TaskDraft {
  title: string;
  description: string;
  categoryId: string;
  listId: string;
  due: string;
  time: string;
  tagNames: string[];
  steps: Subtask[];
}

export function progress(task: Pick<Task, "steps" | "manual" | "version">) {
  const { steps, manual } = task;
  if (task.version !== undefined) return manual;
  if (!steps.length) return Math.min(100, Math.max(0, Math.round(manual)));
  const done = steps.filter(step => step.done).length;
  if (!done) return 0;
  if (done === steps.length) return 100;
  // 即使子项很多，部分完成也不应被取整成未开始或已完成。
  return Math.min(99, Math.max(1, Math.round((done / steps.length) * 100)));
}

export function taskStatus(task: Task) {
  const value = progress(task);
  return value === 0 ? "未开始" : value === 100 ? "已完成" : "进行中";
}

export function localDate(day: string, offset = 0) {
  return dayjs(day).add(offset, "day").format("YYYY-MM-DD");
}
export function byDeadline(a: Task, b: Task) {
  return ((a.due ?? "") + " " + (a.time ?? "24:00")).localeCompare(
    (b.due ?? "") + " " + (b.time ?? "24:00")
  );
}
export function dateLabel(date: string, today: string) {
  if (date === today) return "今天";
  if (localDate(today, 1) === date) return "明天";
  return dayjs(date).format("M月D日");
}

export function activityTime(at: number) {
  const date = dayjs(at);
  return date.format(
    date.isSame(dayjs(), "day") ? "今天 HH:mm" : "M月D日 HH:mm"
  );
}

export function matches(task: Task, view: string, today: string) {
  if (task.trashed) return !task.group && view === "trash";
  switch (view) {
    case "search":
    case "all":
      return true;
    case "completed":
      return progress(task) === 100;
    case "assigned":
      return task.group?.assignee === useUserStore().id && !!task.group;
    case "today":
      return task.due === today;
    case "tomorrow":
      return task.due === localDate(today, 1);
    case "week":
      return !!task.due && task.due >= today && task.due <= localDate(today, 6);
    default:
      return task.listId === view || task.tags.includes(view);
  }
}

export const actionLabels = {
  view: "查看任务",
  edit: "编辑任务",
  date: "设置日期",
  move: "移动至清单",
  tags: "设置标签",
  remove: "删除任务",
  reopen: "恢复未完成",
  update: "更新进度",
  restore: "恢复任务",
  purge: "永久删除"
};
export type TaskAction = keyof typeof actionLabels;

export function actionsFor(task: Task): TaskAction[] {
  if (task.group)
    return !task.group.frozen && task.group.assignee === useUserStore().id
      ? ["view", "update"]
      : ["view"];
  if (task.trashed) return ["restore", "purge"];
  return progress(task) === 100
    ? ["view", "reopen", "remove"]
    : ["view", "edit", "date", "move", "tags", "remove"];
}

export function canToggle(task: Task) {
  return (
    !task.trashed &&
    (!task.group ||
      (!task.group.frozen && task.group.assignee === useUserStore().id))
  );
}

export function toggleCompletion(task: Task) {
  if (!canToggle(task)) return;
  if (progress(task) < 100) {
    task.beforeCompletion = {
      unfinished: task.steps.filter(s => !s.done).map(s => s.id),
      manual: task.manual
    };
    if (task.steps.length) task.steps.forEach(step => (step.done = true));
    else task.manual = 100;
  } else {
    const previous = task.beforeCompletion;
    if (task.steps.length) {
      const unfinished = new Set(
        previous?.unfinished ?? [task.steps[task.steps.length - 1].id]
      );
      task.steps.forEach(step => (step.done = !unfinished.has(step.id)));
    } else task.manual = previous?.manual ?? 0;
    delete task.beforeCompletion;
  }
}

export function emptyFilter() {
  return {
    keyword: "",
    categoryId: "",
    listId: "",
    status: "",
    tagId: "",
    range: [] as string[] | null
  };
}
export type TaskFilterValues = ReturnType<typeof emptyFilter>;
export function passesFilter(task: Task, q: TaskFilterValues) {
  return (
    task.title.toLowerCase().includes(q.keyword.trim().toLowerCase()) &&
    (!q.categoryId || q.categoryId === task.categoryId) &&
    (!q.listId || q.listId === task.listId) &&
    (!q.status || q.status === taskStatus(task)) &&
    (!q.tagId || task.tags.includes(q.tagId)) &&
    (!q.range?.length ||
      (!!task.due && task.due >= q.range[0] && task.due <= q.range[1]))
  );
}
