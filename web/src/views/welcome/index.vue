<script setup lang="ts">
import { computed, ref, watch, nextTick } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import Fold from "~icons/lucide/panel-left-close";
import Expand from "~icons/lucide/panel-left-open";
import Chart from "~icons/lucide/presentation";
import More from "~icons/lucide/ellipsis";
import Plus from "~icons/lucide/plus";
import { useTaskStore } from "@/store/modules/tasks";
import {
  actionsFor,
  emptyFilter,
  passesFilter,
  canToggle,
  progress,
  type Task,
  type TaskAction
} from "@/store/taskModel";
import StudyCalendar from "./StudyCalendar.vue";
import TaskDetailDialog from "./TaskDetailDialog.vue";
import TaskCollections from "./TaskCollections.vue";
import TaskBoard from "./TaskBoard.vue";
import TaskFilter from "./TaskFilter.vue";
import TaskTable from "./TaskTable.vue";
import TaskProgressDialog from "./TaskProgressDialog.vue";

import TaskDetail from "./TaskDetail.vue";
import TaskList from "./TaskList.vue";
import TaskFormDialog from "./TaskFormDialog.vue";
import TaskConfirm from "./TaskConfirm.vue";

defineOptions({ name: "Welcome" });
const detail = ref<InstanceType<typeof TaskDetail>>();
const route = useRoute();
const router = useRouter();
const store = useTaskStore();
const calendar = computed(() => route.path === "/calendar");
const search = computed(() => route.path === "/search");
const manage = computed(() => !search.value && route.query.task === "manage");
const view = computed(() =>
  calendar.value
    ? { id: "all", title: "学习日历" }
    : manage.value
      ? { id: "manage", title: "标签与学习清单" }
      : search.value
        ? { id: "search", title: "搜索任务" }
        : store.currentItem(route.query.task)
);
const table = computed(() =>
  [
    "search",
    "today",
    "tomorrow",
    "week",
    "assigned",
    "inbox",
    "completed",
    "trash"
  ].includes(view.value.id)
);
const filter = ref(emptyFilter());
// 日期网格由日历组件提供范围。其他视图只保存当前查询，不维护第二份任务数组。
watch(
  [calendar, () => view.value.id, () => JSON.stringify(filter.value)],
  (_, __, onCleanup) => {
    if (calendar.value) return;
    const scope = {
      view: view.value.id,
      filter: { ...filter.value, range: filter.value.range?.slice() ?? null }
    };
    if (!scope.filter.keyword) return void store.query(scope);
    const timer = window.setTimeout(() => store.query(scope), 220);
    onCleanup(() => window.clearTimeout(timer));
  },
  { immediate: true }
);
const dialogOpen = ref(false);
const updating = ref<Task>();
const visible = computed(() =>
  store
    .filtered(view.value.id)
    .filter(
      task =>
        (!task.group || calendar.value || view.value.id === "assigned") &&
        passesFilter(task, filter.value)
    )
);
const selected = computed(() =>
  visible.value.find(t => t.id === store.selectedId)
);
const canAdd = computed(
  () => !["assigned", "trash", "completed"].includes(view.value.id)
);
const destination = computed(() =>
  view.value.id.startsWith("list-") ? view.value.title : "收集箱"
);
const draft = ref("");
const formDialog = ref<{ task?: Task; due?: string }>();
const pending = ref<{ task: Task; kind: "complete" | "remove" | "purge" }>();
watch([() => route.path, () => view.value.id], () => {
  filter.value = emptyFilter();
  dialogOpen.value = false;
  updating.value = undefined;
  formDialog.value = undefined;
  draft.value = "";
  pending.value = undefined;
});
watch(
  visible,
  tasks => {
    if (!tasks.some(t => t.id === store.selectedId)) {
      store.selectedId = undefined;
      dialogOpen.value = false;
    }
  },
  { immediate: true }
);
watch(
  () => route.query.taskId,
  id => {
    if (
      route.path === "/welcome" &&
      typeof id === "string" &&
      store.taskAccess(id) === "allowed"
    )
      store.selectedId = id;
  },
  { immediate: true }
);
function created() {
  draft.value = "";
  filter.value = emptyFilter();
  if (!canAdd.value) router.push({ path: "/welcome", query: { task: "all" } });
}
async function add(event: KeyboardEvent) {
  if (event.isComposing || event.repeat) return;
  if (!draft.value.trim()) return ElMessage.warning("请输入任务名称");
  const title = draft.value;
  if ((await store.add(title, view.value.id)) && title === draft.value)
    draft.value = "";
}
function toggle(task: Task) {
  if (!canToggle(task)) return;
  if (task.steps.length && progress(task) < 100)
    pending.value = { task, kind: "complete" };
  else store.toggle(task.id);
}
function command(task: Task, action: TaskAction) {
  if (action === "view" && (table.value || calendar.value)) {
    store.selectedId = task.id;
    dialogOpen.value = true;
    return;
  }
  if (!actionsFor(task).includes(action)) return;
  switch (action) {
    case "edit":
    case "date":
    case "move":
    case "tags":
      formDialog.value = { task };
      break;
    case "remove":
    case "purge":
      pending.value = { task, kind: action };
      break;
    case "update":
      store.selectedId = task.id;
      if (table.value || calendar.value) updating.value = task;
      else nextTick(() => detail.value?.openProgress());
      break;
    case "view":
    case "restore":
    case "reopen":
      store.apply(task.id, action);
      break;
  }
}
function confirm() {
  if (!pending.value) return;
  const { task, kind } = pending.value;
  if (kind === "complete") store.toggle(task.id);
  else store.apply(task.id, kind);
  pending.value = undefined;
}
</script>
<template>
  <el-empty v-if="store.failed" description="任务加载失败"
    ><el-button @click="store.reload()">重试</el-button></el-empty
  >
  <template v-else>
    <div
      v-if="store.loading || store.saving"
      v-loading.fullscreen.lock="true"
    />
    <StudyCalendar
      v-if="calendar"
      :tasks="visible"
      @toggle="toggle"
      @create="formDialog = { due: $event }"
      @select="command($event, 'view')"
    />
    <TaskCollections v-else-if="manage" />
    <TaskBoard
      v-else-if="table"
      :title="view.title"
      :subtitle="
        search
          ? '按名称、类别、状态及标签查询'
          : view.id === 'assigned'
            ? '小组任务'
            : '个人任务'
      "
    >
      <TaskFilter
        :key="view.id"
        v-model="filter"
        :search="search"
        :assigned="view.id === 'assigned'"
        :inbox="view.id === 'inbox'"
        @create="formDialog = {}"
      />
      <TaskTable
        :assigned="view.id === 'assigned'"
        :tasks="visible"
        @command="command"
      />
    </TaskBoard>
    <TaskDetailDialog
      v-if="selected && dialogOpen"
      :key="selected.id"
      :task="selected"
      @close="dialogOpen = false"
      @toggle="toggle(selected)"
      @command="command(selected, $event)"
    />
    <TaskProgressDialog
      v-if="updating"
      :task="updating"
      @close="updating = undefined"
    />
    <div v-if="!calendar && !manage && !table" class="tasks-page">
      <section class="tasks-panel" :aria-label="view.title + '任务列表'">
        <header>
          <el-button
            text
            :aria-label="store.collapsed ? '展开任务菜单' : '折叠任务菜单'"
            :aria-expanded="!store.collapsed"
            @click="store.collapsed = !store.collapsed"
          >
            <component :is="store.collapsed ? Expand : Fold"
          /></el-button>
          <h1>{{ view.title }}</h1>
          <el-button
            text
            aria-label="学习统计"
            @click="router.push('/statistics')"
            ><Chart
          /></el-button>
          <el-button
            text
            class="more"
            aria-label="列表更多操作"
            @click="ElMessage.info('列表更多操作将在后续阶段开放')"
            ><More
          /></el-button>
        </header>
        <el-input
          v-if="canAdd"
          v-model="draft"
          class="quick-task"
          aria-label="快捷添加学习任务"
          :placeholder="'添加学习任务至“' + destination + '”'"
          @keydown.enter="add"
        >
          <template #prefix
            ><el-button
              link
              aria-label="新建学习任务"
              title="新建学习任务"
              @click.stop="formDialog = {}"
              ><Plus aria-hidden="true" /></el-button
          ></template>
        </el-input>
        <TaskList
          :tasks="visible"
          :selected-id="store.selectedId"
          :today="store.today"
          :list-name="store.listName"
          :can-add="canAdd"
          :trash="view.id === 'trash'"
          @select="store.selectedId = $event.id"
          @toggle="toggle"
          @command="command"
        />
      </section>
      <TaskDetail ref="detail" :key="selected?.id" :task="selected" />
    </div>
    <TaskFormDialog
      v-if="formDialog"
      :task="formDialog.task"
      :view="canAdd ? view.id : 'all'"
      :initial-title="draft"
      :initial-due="formDialog.due"
      @created="created"
      @close="formDialog = undefined"
    />
    <TaskConfirm
      v-if="pending"
      :task="pending.task"
      :kind="pending.kind"
      @cancel="pending = undefined"
      @confirm="confirm"
    />
  </template>
</template>
<style scoped lang="scss">
.tasks-page {
  display: grid;
  grid-template-columns: minmax(380px, 1fr) minmax(260px, 43.25%);
  height: 100%;
  font-family: "Noto Sans SC", "PingFang SC", sans-serif;
  color: #202329;
}

.tasks-panel {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
  min-height: 0;
  padding: 20px;

  header {
    display: flex;
    flex: none;
    gap: 9px;
    align-items: center;
    height: 42px;

    .el-button {
      width: 20px;
      height: 28px;
      padding: 0;
      margin: 0;
      color: inherit;
    }

    .el-button:first-child {
      width: 17px;
    }

    .more {
      width: 52px;
      margin-right: 9px;
    }

    :deep(svg) {
      width: 20px;
      height: 20px;
    }

    :deep(svg *) {
      stroke-width: 1.75;
    }
  }

  h1 {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    font-size: 20px;
    font-weight: 700;
    white-space: nowrap;
  }
}

.quick-task {
  --el-input-bg-color: #f5f5f6;
  --el-input-border-radius: 8px;
  --el-input-placeholder-color: #7c879a;
  --el-input-focus-border-color: #2372f7;
  --el-input-border-color: transparent;

  flex: none;
  height: 36px;

  :deep(.el-input__prefix) {
    pointer-events: auto;
  }

  .el-button {
    padding: 0;
  }

  :deep(.el-input__wrapper) {
    padding: 0 12px;
  }

  :deep(svg) {
    width: 16px;
    height: 16px;
    margin-right: 2px;
    color: #7c879a;
  }

  :deep(path) {
    stroke-width: 1.75;
  }
}

@media (width < 960px) {
  .tasks-page {
    grid-template-columns: minmax(280px, 1fr) minmax(250px, 43.25%);
  }
}
</style>
