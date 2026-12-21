import { ElMessage } from "element-plus";
import { isAxiosError } from "axios";
import {
  readTasks,
  readCounts,
  type Scope,
  readDetail,
  readCategories,
  readLabels,
  write,
  payload,
  type Category
} from "@/api/tasks";
import { createTaskMenu } from "../taskMenu";
import { groupAccess } from "../groupAccess";
import { computed, readonly, ref, watch, onScopeDispose } from "vue";
import { defineStore } from "pinia";
import { useEventListener } from "@vueuse/core";
import dayjs from "dayjs";
import { useUserStore } from "./user";
import type { MaintenanceDraft } from "../groupAccess";
import { createCategories } from "@/mocks/tasks";
import type { TaskMenuItem, CollectionKind } from "@/components/TaskMenu/types";
import {
  actionsFor,
  localDate,
  byDeadline,
  canToggle,
  matches,
  progress,
  taskStatus,
  toggleCompletion,
  type Task,
  type TaskDraft,
  type TaskAction
} from "../taskModel";

export const useTaskStore = defineStore("studyflow-tasks", () => {
  const user = useUserStore();
  const shanghai = () =>
    new Date().toLocaleDateString("sv-SE", { timeZone: "Asia/Shanghai" });
  const today = ref(shanghai());
  // 在上海午夜切换，休眠或切回标签页时重新校时。
  let midnight: number;
  function refreshDay() {
    const now = dayjs(
      new Date().toLocaleString("sv-SE", { timeZone: "Asia/Shanghai" })
    );
    today.value = now.format("YYYY-MM-DD");
    window.clearTimeout(midnight);
    midnight = window.setTimeout(
      refreshDay,
      now.add(1, "day").startOf("day").diff(now) + 50
    );
  }
  refreshDay();
  onScopeDispose(() => window.clearTimeout(midnight));
  useEventListener(window, "focus", refreshDay);
  useEventListener(document, "visibilitychange", refreshDay);

  const snapshot = ref({ tasks: [] as Task[], menu: createTaskMenu() });
  const catalog = ref<Category[]>([]);
  const mockCatalog = ref(import.meta.env.DEV ? createCategories() : []);
  const collapsed = ref(false),
    selectedId = ref<string>();
  const loading = ref(false),
    saving = ref(false),
    failed = ref(false);
  let scope: Scope = { view: "all" };
  const counts = ref<Record<string, number>>({});
  // 评论接口留到下一阶段。按当前用户、任务暂存，换账号时清空。
  const comments = new Map<string, Task["comments"]>();
  function query(next: Scope) {
    if (JSON.stringify(next) === JSON.stringify(scope)) return pending;
    scope = next;
    return reload();
  }
  let epoch = 0;
  let pending: Promise<void> | undefined;
  function report(error: unknown) {
    ElMessage.error(
      isAxiosError(error)
        ? error.response?.data?.message || "网络异常，请稍后重试"
        : "任务数据加载失败"
    );
  }
  // 账号切换时立即清空旧快照，旧请求即使最后返回也不能写入新账号。
  function reload() {
    const request = ++epoch;
    loading.value = true;
    pending = Promise.all([
      readTasks(scope),
      readCounts(),
      readLabels("lists"),
      readLabels("tags"),
      readCategories()
    ])
      .then(([rows, totals, lists, tags, types]) => {
        if (request !== epoch) return;
        const menu = createTaskMenu();
        for (const section of menu.sections) {
          if (section.id === "lists") section.items = lists;
          if (section.id === "tags") section.items = tags;
        }
        for (const row of rows) {
          row.comments = comments.get(row.id) ?? [];
        }
        counts.value = totals;
        snapshot.value = { tasks: rows, menu };
        catalog.value = types;
        failed.value = false;
      })
      .catch(error => {
        if (request === epoch) {
          failed.value = true;
          report(error);
        }
      })
      .finally(() => {
        if (request === epoch) loading.value = false;
      });
    return pending;
  }
  watch(
    () => user.id,
    id => {
      epoch++;
      comments.clear();
      scope = { view: "all" };
      counts.value = {};
      selectedId.value = undefined;
      collapsed.value = false;
      saving.value = loading.value = failed.value = false;
      snapshot.value = { tasks: [], menu: createTaskMenu() };
      catalog.value = [];
      if (id) void reload();
    },
    { immediate: true, flush: "sync" }
  );

  async function loadDetail(id: string) {
    const target = snapshot.value.tasks.find(t => t.id === id && !t.trashed);
    if (!target) return;
    const request = epoch;
    try {
      const detail = await readDetail(id);
      if (request === epoch && target.version === detail.version)
        Object.assign(target, detail, { comments: target.comments });
      else if (request === epoch) await reload();
    } catch (error) {
      if (request === epoch) report(error);
    }
  }
  // 写入只提交一次；回读失败时禁止重发已经成功的创建请求。
  async function commit(
    operation: () => Promise<string | undefined>,
    select = false
  ) {
    if (!user.id || saving.value || loading.value || failed.value) return false;
    const actor = user.id;
    saving.value = true;
    try {
      const id = await operation();
      if (user.id !== actor) return false;
      await reload();
      if (actor !== user.id) return false;
      if (select && id) selectedId.value = id;
      return true;
    } catch (error) {
      if (actor === user.id) {
        report(error);
        if (
          isAxiosError(error) &&
          [404, 409].includes(error.response?.status ?? 0)
        )
          await reload();
      }
      return false;
    } finally {
      if (actor === user.id) saving.value = false;
    }
  }
  watch(today, () => {
    if (user.id) void reload();
  });
  const validCategory = (id: string) =>
    !id || catalog.value.some(c => c.id === id && c.enabled);
  const access = groupAccess(() => user.businessId, today.value, validCategory);
  const tasks = computed(() =>
    user.account?.enabled
      ? [...snapshot.value.tasks, ...access.visible.value]
      : []
  );
  const menu = computed(() => {
    const data = snapshot.value.menu;
    function withCount(item: TaskMenuItem) {
      const count =
        item.id === "assigned"
          ? access.visible.value.filter(
              t => matches(t, "assigned", today.value) && progress(t) < 100
            ).length
          : (counts.value[item.id] ?? 0);
      return { ...item, count };
    }
    return {
      shortcuts: data.shortcuts.map(withCount),
      sections: data.sections.map(section => ({
        ...section,
        items: section.items.map(withCount)
      })),
      archive: data.archive.map(withCount)
    };
  });
  const items = computed(() => [
    ...menu.value.shortcuts,
    ...menu.value.sections.flatMap(s => s.items),
    ...menu.value.archive
  ]);
  function currentItem(key: unknown) {
    return items.value.find(item => item.id === key) ?? menu.value.shortcuts[0];
  }
  function listName(task: Task) {
    return task.group
      ? (access.api.groups.value.find(g => g.id === task.group?.id)?.name ?? "")
      : currentItem(task.listId).title;
  }
  function filtered(view: string) {
    const result = tasks.value
      .filter(task => matches(task, view, today.value))
      .map(t => (t.group ? (readonly(t) as Task) : t));
    return view === "week" ? result.sort(byDeadline) : result;
  }
  const categories = computed(() =>
    readonly(catalog.value.map(c => ({ ...c, title: c.name })))
  );
  const lists = computed(
    () => snapshot.value.menu.sections.find(s => s.id === "lists")!.items
  );
  const tags = computed(
    () => snapshot.value.menu.sections.find(s => s.id === "tags")!.items
  );
  const tagName = (title: string) =>
    title
      .trim()
      .replace(/^#+\s*/, "")
      .trim();
  function draftFor(view: string, task?: Task): TaskDraft {
    const due = ["today", "tomorrow", "week"].includes(view)
      ? localDate(today.value, view === "tomorrow" ? 1 : 0)
      : "";
    const ids = task?.tags ?? (view.startsWith("tag-") ? [view] : []);
    return {
      title: task?.title ?? "",
      description: task?.description ?? "",
      categoryId: task?.categoryId ?? "",
      listId: task?.listId ?? (view.startsWith("list-") ? view : ""),
      due: task ? (task.due ?? "") : due,
      time: task?.time ?? "",
      tagNames: ids.map(id => tagName(currentItem(id).title)),
      steps: task?.steps.map(step => ({ ...step })) ?? []
    };
  }

  const collections = computed(() =>
    [...lists.value, ...tags.value].map(item => ({
      ...item,
      kind: item.id.startsWith("list-")
        ? ("lists" as const)
        : ("tags" as const),
      total: item.total ?? 0
    }))
  );
  function collectionItems(kind: CollectionKind) {
    return kind === "lists" ? lists.value : tags.value;
  }
  function collectionName(kind: CollectionKind, raw: string) {
    return kind === "tags" ? tagName(raw) : raw.trim();
  }
  function nameError(kind: CollectionKind, raw: string, id?: string) {
    const name = collectionName(kind, raw);
    if (!name) return "名称不能为空";
    if (
      collectionItems(kind).some(
        item => item.id !== id && collectionName(kind, item.title) === name
      )
    )
      return "名称已存在";
    return "";
  }

  async function saveCollection(
    kind: CollectionKind,
    raw: string,
    id?: string,
    version?: number
  ) {
    if (nameError(kind, raw, id)) return false;
    const item = collectionItems(kind).find(i => i.id === id);
    if (id && !item) return false;
    return commit(() =>
      write(
        id ? "patch" : "post",
        kind + (id ? "/" + id.split("-")[1] : ""),
        { name: collectionName(kind, raw) },
        version
      )
    );
  }
  function deleteCollection(kind: CollectionKind, id: string) {
    const item = collectionItems(kind).find(i => i.id === id);
    if (item)
      return commit(() =>
        write("delete", kind + "/" + id.split("-")[1], undefined, item.version)
      );
  }
  async function saveTask(
    draft: TaskDraft,
    view: string,
    id?: string,
    version?: number
  ) {
    const original = snapshot.value.tasks.find(t => t.id === id);
    if (id && (!original || !actionsFor(original).includes("edit")))
      return false;
    if (!id && ["trash", "completed", "assigned"].includes(view)) return false;
    return commit(
      () =>
        write(
          id ? "patch" : "post",
          id ? "tasks/" + id : "tasks",
          payload(draft),
          version
        ),
      true
    );
  }
  function add(title: string, view: string) {
    return saveTask({ ...draftFor(view), title }, view);
  }
  function apply(id: string, action: TaskAction) {
    const task = tasks.value.find(t => t.id === id);
    if (!task || !actionsFor(task).includes(action)) return;
    switch (action) {
      case "view":
        selectedId.value = id;
        break;
      case "remove":
        return commit(() =>
          write("delete", "tasks/" + id, undefined, task.version)
        );
      case "restore":
        return commit(() =>
          write("post", "tasks/" + id + "/restore", undefined, task.version)
        );
      case "purge":
        return commit(() =>
          write("delete", "tasks/" + id + "/permanent", undefined, task.version)
        );
      case "reopen":
        return toggle(id);
    }
  }
  // 仅开发环境的已分配小组任务保留原有模拟操作，个人任务始终使用接口。
  function changeProgress(
    id: string,
    change: (task: Task) => void,
    note?: string
  ) {
    const task = tasks.value.find(t => t.id === id);
    if (!import.meta.env.DEV || !task?.group || !canToggle(task)) return;
    const from = progress(task);
    change(task);
    const to = progress(task);
    if (from !== to) {
      const at = Date.now();
      task.completedAt = to === 100 ? at : undefined;
      task.history.unshift({ at, from, to, note: note?.trim() });
    }
  }
  function toggle(id: string) {
    const task = tasks.value.find(t => t.id === id);
    if (!task || !canToggle(task)) return;
    if (task.group) return changeProgress(id, toggleCompletion);
    return commit(() =>
      write(
        "put",
        "tasks/" + id + "/completion",
        { completed: progress(task) !== 100, confirmRemaining: true },
        task.version
      )
    );
  }
  function record(id: string, value: number, note: string, version?: number) {
    const target = tasks.value.find(t => t.id === id);
    if (
      !target ||
      !canToggle(target) ||
      !Number.isInteger(value) ||
      value < 0 ||
      value > 100
    )
      return false;
    if (!target.group)
      return commit(() =>
        write(
          "put",
          "tasks/" + id + "/progress",
          { progress: value, note },
          version
        )
      );
    if (value === progress(target)) {
      // 仅修改本次进度的说明，不制造相同百分比的变更记录。
      const latest = target.history[0];
      if (latest && latest.to === value) latest.note = note.trim();
      else target.progressNote = note.trim();
      return true;
    }
    if (target.steps.length) return false;
    changeProgress(
      id,
      task => {
        if (value === 100) toggleCompletion(task);
        else {
          task.manual = value;
          delete task.beforeCompletion;
        }
      },
      note
    );
    return true;
  }
  function saveStep(id: string, title: string, stepId?: string) {
    const task = snapshot.value.tasks.find(t => t.id === id);
    if (!task || !title.trim()) return false;
    return commit(() =>
      write(
        stepId ? "patch" : "post",
        "tasks/" + id + "/steps" + (stepId ? "/" + stepId : ""),
        { title },
        task.version
      )
    );
  }
  function changeStep(id: string, stepId: string, action: "toggle" | "remove") {
    const task = snapshot.value.tasks.find(t => t.id === id);
    if (task) {
      const step = task.steps.find(s => s.id === stepId);
      if (!step) return;
      return commit(() =>
        write(
          action === "toggle" ? "patch" : "delete",
          "tasks/" + id + "/steps/" + stepId,
          action === "toggle" ? { done: !step.done } : undefined,
          task.version
        )
      );
    }
    changeProgress(id, task => {
      const index = task.steps.findIndex(step => step.id === stepId);
      if (index < 0 || (action === "remove" && task.group)) return;
      delete task.beforeCompletion;
      if (action === "toggle") task.steps[index].done = !task.steps[index].done;
      else {
        if (task.steps.length === 1) task.manual = progress(task);
        task.steps.splice(index, 1);
      }
    });
  }
  function comment(id: string, content: string) {
    const task = tasks.value.find(t => t.id === id);
    if (!import.meta.env.DEV || !task || !canToggle(task) || !content.trim())
      return;
    if (!task.group) comments.set(id, task.comments);
    task.comments.push({
      at: Date.now(),
      authorId: user.businessId,
      name: user.nickname || user.username,
      avatar: user.avatar,
      content: content.trim()
    });
  }
  const platformRows = computed(() =>
    user.canAdmin
      ? [...snapshot.value.tasks, ...access.platform.value.tasks].filter(
          t => !t.trashed
        )
      : []
  );
  return {
    ...access.api,
    managedCategories: computed(() =>
      user.canAdmin
        ? mockCatalog.value.map(c => ({
            ...c,
            name: c.title,
            leader: "",
            count: platformRows.value.filter(t => t.categoryId === c.id).length
          }))
        : []
    ),
    maintainCategory({ id, name, description, enabled }: MaintenanceDraft) {
      const title = name.trim();
      if (
        !user.canAdmin ||
        !title ||
        typeof enabled !== "boolean" ||
        mockCatalog.value.some(
          c => c.id !== id && c.title.toLowerCase() === title.toLowerCase()
        )
      )
        return false;
      const fields = { title, description: description.trim(), enabled };
      if (!id) mockCatalog.value.push({ id: crypto.randomUUID(), ...fields });
      else {
        const c = mockCatalog.value.find(c => c.id === id);
        if (!c) return false;
        Object.assign(c, fields);
      }
      return true;
    },
    leadsGroup: (id: string) =>
      user.canAdmin && access.platform.value.leaders.has(id),
    platformTotals: computed(() => {
      if (!user.canAdmin) return;
      const rows = platformRows.value;
      const counts = { 已完成: 0, 进行中: 0, 未开始: 0 };
      for (const task of rows) counts[taskStatus(task)]++;
      const groupTotals = access.api.managedGroups.value
        .filter(g => g.enabled)
        .map(({ id, name, count, done }) => ({ id, name, total: count, done }));
      return {
        counts,
        groupTotals,
        groups: groupTotals.length,
        total: rows.length,
        done: counts.已完成
      };
    }),
    taskAccess(id: string) {
      if (tasks.value.some(t => t.id === id && !t.trashed)) return "allowed";
      return access.hasTask(id) ? "denied" : "missing";
    },
    loading,
    saving,
    failed,
    reload,
    loadDetail,
    query,
    today,
    menu,
    collapsed,
    selectedId,
    currentItem,
    listName,
    filtered,
    collections,
    collectionName,
    nameError,
    saveCollection,
    deleteCollection,
    categories,
    lists,
    tags,
    tagName,
    draftFor,
    saveTask,
    add,
    apply,
    toggle,
    record,
    saveStep,
    changeStep,
    comment
  };
});
