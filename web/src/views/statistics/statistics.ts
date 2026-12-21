import type { Announcement } from "@/store/modules/announcements";

interface Bucket {
  id: string;
  name: string;
  done: number;
  total: number;
  rate: number;
}
interface Counts {
  total: number;
  done: number;
  pending: number;
  active: number;
  rate: number;
}
export interface Personal extends Counts {
  trend: { date: string; count: number }[];
  lists: Bucket[];
}
export interface Platform extends Counts {
  userCount: number;
  groupCount: number;
  groups: Bucket[];
  recentAnnouncements: Announcement[];
}
export const rate = (value: number, total: number) =>
  total ? Math.round((value * 100) / total) : 0;
export function countsOf(row: Counts) {
  return { 已完成: row.done, 进行中: row.active, 未开始: row.pending };
}
// 只转换图表字段与图例，任务范围、完成日期和完成率由数据库聚合决定。
export function chartData(data: Personal) {
  const counts = countsOf(data);
  return {
    total: data.total,
    percent: data.rate,
    counts,
    dates: data.trend.map(d => d.date),
    trend: data.trend.map(d => d.count),
    states: Object.entries(counts).map(([name, value], i) => ({
      name,
      value,
      share: rate(value, data.total),
      color: ["#22a06b", "#2372f7", "#c9ced9"][i]
    })),
    lists: data.lists.map(l => ({ ...l, title: l.name, percent: l.rate }))
  };
}
