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
  actionLabels,
  canToggle,
  progress,
  type Task,
  type TaskAction
} from "@/store/taskModel";
import TaskDetail from "./TaskDetail.vue";
import TaskList from "./TaskList.vue";
import TaskFormDialog from "./TaskFormDialog.vue";
import TaskConfirm from "./TaskConfirm.vue";

defineOptions({ name: "Welcome" });
const detail = ref<InstanceType<typeof TaskDetail>>();
const route = useRoute();
const router = useRouter();
const store = useTaskStore();
const view = computed(() => store.currentItem(route.query.task));
const visible = computed(() => store.filtered(view.value.id));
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
const formDialog = ref<{ task?: Task }>();
const pending = ref<{ task: Task; kind: "complete" | "remove" | "purge" }>();
watch(
  () => view.value.id,
  () => {
    formDialog.value = undefined;
    draft.value = "";
    pending.value = undefined;
  }
);
watch(
  visible,
  tasks => {
    if (!tasks.some(t => t.id === store.selectedId))
      store.selectedId = undefined;
  },
  { immediate: true }
);
function add(event: KeyboardEvent) {
  if (event.isComposing || event.repeat) return;
  if (!draft.value.trim()) return ElMessage.warning("请输入任务名称");
  store.add(draft.value, view.value.id);
  draft.value = "";
}
function toggle(task: Task) {
  if (!canToggle(task)) return;
  if (task.steps.length && progress(task) < 100)
    pending.value = { task, kind: "complete" };
  else store.toggle(task.id);
}
function command(task: Task, action: TaskAction) {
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
      nextTick(() => detail.value?.openProgress());
      break;
    case "view":
    case "restore":
    case "reopen":
      store.apply(task.id, action);
      break;
    default:
      ElMessage.info(actionLabels[action] + "功能将在后续阶段开放");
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
  <div class="tasks-page">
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
    <TaskFormDialog
      v-if="formDialog"
      :task="formDialog.task"
      :view="view.id"
      :initial-title="draft"
      @created="draft = ''"
      @close="formDialog = undefined"
    />
    <TaskConfirm
      v-if="pending"
      :task="pending.task"
      :kind="pending.kind"
      @cancel="pending = undefined"
      @confirm="confirm"
    />
  </div>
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
