import dayjs from "dayjs";
import { localDate, taskStatus, type Task } from "@/store/taskModel";
import type { TaskMenuItem } from "@/components/TaskMenu/types";
export const rate = (value: number, total: number) =>
  total ? Math.round((value * 100) / total) : 0;
export function summarize(
  tasks: Task[],
  lists: TaskMenuItem[],
  today: string,
  period: number
) {
  const dates = Array.from({ length: period }, (_, i) =>
    localDate(today, i + 1 - period)
  );
  const trend = dates.map(() => 0);
  const counts = { 已完成: 0, 进行中: 0, 未开始: 0 };
  const rates = lists.map(item => ({
    id: item.id,
    title: item.title,
    total: 0,
    done: 0
  }));
  const byList = new Map(rates.map(item => [item.id, item]));
  // 本期工作量包括仍未完成的个人任务与期内完成的个人任务。
  for (const task of tasks) {
    if (task.group || task.trashed) continue;
    const status = taskStatus(task);
    if (status === "已完成") {
      if (task.completedAt == null) continue;
      const index = dates.indexOf(dayjs(task.completedAt).format("YYYY-MM-DD"));
      if (index < 0) continue;
      trend[index]++;
    }
    counts[status]++;
    const list = byList.get(task.listId);
    if (list) {
      list.total++;
      if (status === "已完成") list.done++;
    }
  }
  const total = counts.已完成 + counts.进行中 + counts.未开始;
  const states = Object.entries(counts).map(([name, value], i) => ({
    name,
    value,
    share: rate(value, total),
    color: ["#22a06b", "#2372f7", "#c9ced9"][i]
  }));
  return {
    dates,
    trend,
    total,
    counts,
    states,
    percent: rate(counts.已完成, total),
    lists: rates.map(list => ({
      ...list,
      percent: rate(list.done, list.total)
    }))
  };
}
