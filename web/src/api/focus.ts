import { api } from "./modules";

export interface FocusSession {
  id: string;
  minutes: 25 | 50 | 90;
  state: "RUNNING" | "PAUSED" | "COMPLETED" | "ENDED";
  version: number;
  startedMs: number;
  endedMs: number | null;
  pausedMs: number;
  elapsedMs: number;
  earned: number;
}
export interface Reward {
  id: string;
  size: 84 | 120 | 160;
  seed: number;
  earnedMs: number;
}
export interface Snapshot {
  session: FocusSession | null;
  nowMs: number;
  todayMs: number;
  rewards: Reward[];
  total: number;
}
export type Action = "pause" | "resume" | "end" | "complete";
export const focusApi = {
  state: () => api<Snapshot>("focus"),
  start: (minutes: FocusSession["minutes"]) =>
    api<Snapshot>("focus/start", "post", {
      minutes,
      requestId: crypto.randomUUID()
    }),
  act: ({ id, version }: FocusSession, action: Action) =>
    api<Snapshot>(`focus/${id}/${action}`, "post", undefined, version)
};
