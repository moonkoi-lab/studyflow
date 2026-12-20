import { people } from "@/mocks/groups";
import { demoAccount } from "@/mocks/registration";
import { groupAccess } from "../groupAccess";
import { computed, readonly, ref, watch, onScopeDispose } from "vue";
import { defineStore } from "pinia";
import { useEventListener } from "@vueuse/core";
import dayjs from "dayjs";
import { useUserStore } from "./user";
import type { MaintenanceDraft } from "../groupAccess";
import { createCategories, createTaskSnapshot } from "@/mocks/tasks";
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
  const today = ref(dayjs().format("YYYY-MM-DD"));
  // 在本地午夜切换，休眠或切回标签页时重新校时。
  let midnight: number;
  function refreshDay() {
    const now = dayjs();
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
  const accounts = ref(
    new Map<string, ReturnType<typeof createTaskSnapshot>>()
  );
  for (const { id } of people)
    if (demoAccount(id))
      accounts.value.set(id, createTaskSnapshot(today.value));
  function accountTasks() {
    const id = user.businessId;
    const saved = accounts.value.get(id);
    if (saved) return saved;
    const data = createTaskSnapshot(today.value);
    if (!demoAccount(id)) {
      data.tasks = [];
      for (const section of data.menu.sections) section.items = [];
    }
    if (id) accounts.value.set(id, data);
    return data;
  }
  const snapshot = ref(accountTasks());
  const collapsed = ref(false);
  const selectedId = ref<string>();
  watch(
    () => user.businessId,
    () => {
      today.value = dayjs().format("YYYY-MM-DD");
      snapshot.value = accountTasks();
      selectedId.value = undefined;
      collapsed.value = false;
    },
    { flush: "sync" }
  );

  const catalog = ref(createCategories());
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
      const archive = item.id === "completed" || item.id === "trash";
      const count = tasks.value.filter(
        t => matches(t, item.id, today.value) && (archive || progress(t) < 100)
      ).length;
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
  const categories = computed(() => readonly(catalog.value));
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
      total: filtered(item.id).length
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
  function saveCollection(kind: CollectionKind, raw: string, id?: string) {
    if (nameError(kind, raw, id)) return;
    const list = kind === "lists";
    if (!user.account?.enabled) return;
    const items = collectionItems(kind);
    const title = list ? raw.trim() : "# " + tagName(raw);
    if (id) {
      const item = items.find(item => item.id === id);
      if (!item) return;
      item.title = title;
      return id;
    }
    const key = (list ? "list-" : "tag-") + crypto.randomUUID();
    items.push({
      id: key,
      title,
      created: today.value,
      ...(list ? { icon: "folder", color: "#2372F7" } : {})
    });
    return key;
  }
  function deleteCollection(kind: CollectionKind, id: string) {
    if (!user.account?.enabled) return;
    const items = collectionItems(kind);
    const index = items.findIndex(item => item.id === id);
    if (index < 0) return;
    for (const task of tasks.value) {
      if (task.group) continue;
      if (kind === "tags") task.tags = task.tags.filter(tag => tag !== id);
      else if (task.listId === id) task.listId = "inbox";
    }
    items.splice(index, 1);
  }
  // 仅在提交成功时把草稿中的新标签加入个人菜单。
  function resolveTags(names: string[]) {
    return [...new Set(names.map(tagName).filter(Boolean))].map(name => {
      const existing = tags.value.find(tag => tagName(tag.title) === name);
      return existing?.id ?? saveCollection("tags", name)!;
    });
  }
  function saveTask(draft: TaskDraft, view: string, id?: string) {
    if (!user.account?.enabled) return false;
    const original = tasks.value.find(t => t.id === id);
    if (
      draft.categoryId !== original?.categoryId &&
      !validCategory(draft.categoryId)
    )
      return false;
    if (id && (!original || !actionsFor(original).includes("edit")))
      return false;
    if (!id && ["trash", "completed", "assigned"].includes(view)) return false;
    if (
      (draft.listId &&
        draft.listId !== "inbox" &&
        !lists.value.some(l => l.id === draft.listId)) ||
      !draft.title.trim() ||
      draft.steps.some(step => !step.title.trim()) ||
      draft.tagNames.some(name => !tagName(name))
    )
      return false;
    const fields = {
      title: draft.title.trim(),
      description: draft.description.trim(),
      categoryId: draft.categoryId || undefined,
      listId: draft.listId || "inbox",
      due: draft.due || undefined,
      time: (draft.due && draft.time) || undefined,
      tags: resolveTags(draft.tagNames),
      steps: draft.steps.map(step => ({ ...step, title: step.title.trim() }))
    };
    if (original) {
      changeProgress(original.id, task => {
        if (task.steps.length && !fields.steps.length)
          task.manual = progress(task);
        Object.assign(task, fields);
      });
      selectedId.value = original.id;
    } else {
      const task: Task = {
        ...fields,
        id: crypto.randomUUID(),
        history: [],
        comments: [],
        manual: 0
      };
      if (progress(task) === 100) task.completedAt = Date.now();
      snapshot.value.tasks.unshift(task);
      selectedId.value = task.id;
    }
    return true;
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
        task.trashed = true;
        break;
      case "restore":
        if (!lists.value.some(list => list.id === task.listId))
          task.listId = "inbox";
        task.trashed = false;
        break;
      case "purge":
        snapshot.value.tasks = snapshot.value.tasks.filter(t => t.id !== id);
        break;
      case "reopen":
        toggle(id);
        break;
    }
  }
  // 所有影响进度的写入经过同一入口，不为改名或相同百分比追加记录。
  function changeProgress(
    id: string,
    change: (task: Task) => void,
    note?: string
  ) {
    const task = tasks.value.find(t => t.id === id);
    if (!task || !canToggle(task)) return;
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
    changeProgress(id, toggleCompletion);
  }
  function record(id: string, value: number, note: string) {
    const target = tasks.value.find(t => t.id === id);
    if (
      !target ||
      !canToggle(target) ||
      !Number.isInteger(value) ||
      value < 0 ||
      value > 100
    )
      return false;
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
    if (!title.trim()) return;
    changeProgress(id, task => {
      if (task.group) return;
      if (stepId) {
        const step = task.steps.find(s => s.id === stepId);
        if (step) step.title = title.trim();
      } else {
        delete task.beforeCompletion;
        task.steps.push({
          id: crypto.randomUUID(),
          title: title.trim(),
          done: false
        });
      }
    });
  }
  function changeStep(id: string, stepId: string, action: "toggle" | "remove") {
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
    if (!task || !canToggle(task) || !content.trim()) return;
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
      ? [
          ...Array.from(accounts.value.values()).flatMap(a => a.tasks),
          ...access.platform.value.tasks
        ].filter(t => !t.trashed)
      : []
  );
  return {
    ...access.api,
    managedCategories: computed(() =>
      user.canAdmin
        ? catalog.value.map(c => ({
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
        catalog.value.some(
          c => c.id !== id && c.title.toLowerCase() === title.toLowerCase()
        )
      )
        return false;
      const fields = { title, description: description.trim(), enabled };
      if (!id) catalog.value.push({ id: crypto.randomUUID(), ...fields });
      else {
        const c = catalog.value.find(c => c.id === id);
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
      return access.hasTask(id) ||
        Array.from(accounts.value.values()).some(a =>
          a.tasks.some(t => t.id === id && !t.trashed)
        ) ||
        createTaskSnapshot(today.value).tasks.some(
          t => t.id === id && !t.trashed
        )
        ? "denied"
        : "missing";
    },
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
