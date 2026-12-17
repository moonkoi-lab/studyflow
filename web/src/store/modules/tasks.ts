import { computed, ref, watch } from "vue";
import { defineStore } from "pinia";
import dayjs from "dayjs";
import { useUserStore } from "./user";
import { createTaskSnapshot } from "@/mocks/tasks";
import type { TaskMenuItem } from "@/components/TaskMenu/types";
import {
  actionsFor,
  canToggle,
  matches,
  progress,
  toggleCompletion,
  type Task,
  type TaskDraft,
  type TaskAction
} from "../taskModel";

export const useTaskStore = defineStore("studyflow-tasks", () => {
  const user = useUserStore();
  const today = ref(dayjs().format("YYYY-MM-DD"));
  const snapshot = ref(createTaskSnapshot(user.username, today.value));
  const collapsed = ref(false);
  const selectedId = ref<string>();
  watch(
    () => user.username,
    username => {
      today.value = dayjs().format("YYYY-MM-DD");
      snapshot.value = createTaskSnapshot(username, today.value);
      selectedId.value = undefined;
      collapsed.value = false;
    }
  );

  const tasks = computed(() => snapshot.value.tasks);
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
    return task.group?.name ?? currentItem(task.listId).title;
  }
  function filtered(view: string) {
    return tasks.value.filter(task => matches(task, view, today.value));
  }
  const categories = computed(() => snapshot.value.categories);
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
      ? dayjs(today.value)
          .add(view === "tomorrow" ? 1 : 0, "day")
          .format("YYYY-MM-DD")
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

  // 仅在提交成功时把草稿中的新标签加入个人菜单。
  function resolveTags(names: string[]) {
    return [...new Set(names.map(tagName).filter(Boolean))].map(name => {
      const existing = tags.value.find(tag => tagName(tag.title) === name);
      if (existing) return existing.id;
      const id = "tag-" + crypto.randomUUID();
      tags.value.push({ id, title: "# " + name });
      return id;
    });
  }
  function saveTask(draft: TaskDraft, view: string, id?: string) {
    const original = tasks.value.find(t => t.id === id);
    if (id && (!original || !actionsFor(original).includes("edit")))
      return false;
    if (!id && ["trash", "completed", "assigned"].includes(view)) return false;
    if (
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
      tasks.value.unshift(task);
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
        task.trashed = false;
        break;
      case "purge":
        snapshot.value.tasks = tasks.value.filter(t => t.id !== id);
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
      task.history.unshift({ at: Date.now(), from, to, note: note?.trim() });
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
    if (!task || task.trashed || !content.trim()) return;
    task.comments.push({
      at: Date.now(),
      name: user.nickname || user.username,
      avatar: user.avatar,
      content: content.trim()
    });
  }
  return {
    snapshot,
    today,
    menu,
    collapsed,
    selectedId,
    currentItem,
    listName,
    filtered,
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
