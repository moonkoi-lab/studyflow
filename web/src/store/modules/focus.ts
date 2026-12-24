import { computed, onScopeDispose, ref, shallowRef } from "vue";
import { defineStore } from "pinia";
import { ElMessageBox } from "element-plus";
import {
  focusApi,
  type FocusSession,
  type Snapshot,
  type Action
} from "@/api/focus";
import { reportApi } from "@/api/modules";

const day = 86400000;
const shanghaiDay = (time: number) => Math.floor((time + 28800000) / day);

export function formatFocusTime(ms: number) {
  const seconds = Math.floor(ms / 1000);
  return [Math.floor(seconds / 60), seconds % 60]
    .map(n => String(n).padStart(2, "0"))
    .join(":");
}

/** 由已登录工作区持有。页面和浮岛只消费同一份快照，路由切换不重启计时。 */
export const useFocusStore = defineStore("focus", () => {
  const data = shallowRef<Snapshot>();
  const busy = ref(false),
    failed = ref(false),
    delta = ref(0);
  const session = computed(() => data.value?.session);
  const running = computed(() => session.value?.state === "RUNNING");
  const target = computed(() => (session.value?.minutes ?? 25) * 60000);
  const extra = computed(() =>
    running.value
      ? Math.min(delta.value, target.value - session.value!.elapsedMs)
      : 0
  );
  const elapsed = computed(() => (session.value?.elapsedMs ?? 0) + extra.value);
  const active = computed(
    () => running.value || session.value?.state === "PAUSED"
  );
  const remaining = computed(() =>
    formatFocusTime(target.value - Math.floor(elapsed.value / 1000) * 1000)
  );
  const progress = computed(() => (elapsed.value / target.value) * 100);
  const today = computed(() => {
    const row = data.value;
    if (!row) return 0;
    const midnight = shanghaiDay(row.nowMs + delta.value) * day - 28800000;
    return midnight > row.nowMs
      ? Math.max(0, row.nowMs + extra.value - midnight)
      : row.todayMs + extra.value;
  });
  let anchor = 0,
    lastAttempt = 0,
    timer = 0,
    disposed = false,
    again = false;
  let pendingRead: Promise<void> | undefined;
  let channel: BroadcastChannel | undefined;
  // 串行接收服务端快照，标签页只广播失效通知，绝不接收其他页面提交的奖励值。
  async function sync() {
    if (disposed) return;
    if (pendingRead || busy.value) {
      again = true;
      return;
    }
    pendingRead = request(focusApi.state, false);
    await pendingRead;
    pendingRead = undefined;
    if (again) {
      again = false;
      void sync();
    }
  }
  async function request(fetch: () => Promise<Snapshot>, write: boolean) {
    lastAttempt = performance.now();
    if (write) busy.value = true;
    try {
      const snapshot = await fetch();
      if (disposed) return;
      data.value = snapshot;
      anchor = performance.now();
      delta.value = 0;
      failed.value = false;
      if (write) channel?.postMessage("changed");
    } catch (e) {
      if (disposed) return;
      if (write || !failed.value) reportApi(e);
      failed.value = true;
      if (write) again = true;
    } finally {
      busy.value = false;
      if (write && again) {
        again = false;
        void sync();
      }
    }
  }
  async function submit(action: Action | FocusSession["minutes"]) {
    const current = session.value;
    if (busy.value || disposed || !data.value) return;
    if (action === "end") {
      try {
        await ElMessageBox.confirm(
          "未满 25 分钟的部分不会获得学士帽，确定结束本次专注吗？",
          "结束专注",
          { confirmButtonText: "结束专注", cancelButtonText: "取消" }
        );
      } catch {
        return;
      }
    }
    // 点击恰好遇到后台校准时，等待响应，再核对用户操作的仍是同一版本。
    while (pendingRead) await pendingRead;
    if (
      disposed ||
      busy.value ||
      failed.value ||
      current?.id !== session.value?.id ||
      current?.version !== session.value?.version
    )
      return;
    if (typeof action === "number")
      await request(() => focusApi.start(action), true);
    else if (current) await request(() => focusApi.act(current, action), true);
  }
  function tick() {
    if (document.hidden || disposed) return;
    const now = performance.now();
    delta.value = Math.max(0, now - anchor);
    if (busy.value || pendingRead) return;
    if (failed.value) {
      if (now - lastAttempt > 5000) void sync();
      return;
    }
    // 按时间差展示，后台节流不会丢秒。到达奖励阈值后向服务端重新查询。
    if (running.value && elapsed.value >= target.value) {
      void submit("complete");
      return;
    }
    if (
      (running.value &&
        Math.floor(elapsed.value / 1500000) > (session.value?.earned ?? 0)) ||
      now - lastAttempt >= 15000
    )
      void sync();
  }
  function wake() {
    if (!document.hidden) void sync();
  }
  function connect() {
    if (timer || disposed) return;
    if ("BroadcastChannel" in window) {
      channel = new BroadcastChannel("studyflow-focus");
      channel.onmessage = wake;
    }
    document.addEventListener("visibilitychange", wake);
    window.addEventListener("pageshow", wake);
    timer = window.setInterval(tick, 200);
    void sync();
  }
  onScopeDispose(() => {
    data.value = undefined;
    busy.value = false;
    failed.value = false;
    disposed = true;
    channel?.close();
    clearInterval(timer);
    document.removeEventListener("visibilitychange", wake);
    window.removeEventListener("pageshow", wake);
  });
  return {
    data,
    busy,
    failed,
    elapsed,
    remaining,
    progress,
    active,
    today,
    session,
    connect,
    submit,
    sync
  };
});
