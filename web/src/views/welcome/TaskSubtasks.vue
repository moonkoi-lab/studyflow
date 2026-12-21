<script setup lang="ts">
import { nextTick, ref, computed } from "vue";
import type { InputInstance } from "element-plus";
import Plus from "~icons/lucide/plus";
import Edit from "~icons/lucide/square-pen";
import Delete from "~icons/lucide/trash-2";
import { canToggle, type Task, type Subtask } from "@/store/taskModel";
import { useTaskStore } from "@/store/modules/tasks";
import TaskCheckbox from "./TaskCheckbox.vue";
const props = defineProps<{ task: Task }>();
const store = useTaskStore();
const editor = ref<InputInstance[]>([]);
const rows = computed(() =>
  editing.value === "new"
    ? [...props.task.steps, { id: "new", title: "", done: false }]
    : props.task.steps
);
const draft = ref("");
const editing = ref<string>();
function start(step?: Subtask) {
  editing.value = step?.id ?? "new";
  draft.value = step?.title ?? "";
  nextTick(() => editor.value[0]?.focus());
}
async function save() {
  if (!draft.value.trim() || !editing.value) return;
  if (
    await store.saveStep(
      props.task.id,
      draft.value,
      editing.value === "new" ? undefined : editing.value
    )
  )
    editing.value = undefined;
}
function onEnter(event: KeyboardEvent) {
  if (!event.isComposing && !event.repeat) save();
}
</script>
<template>
  <section class="subtasks" aria-label="学习子项">
    <template v-for="step in rows" :key="step.id">
      <div v-if="editing !== step.id" class="step">
        <TaskCheckbox
          :label="step.title"
          :checked="step.done"
          :disabled="!canToggle(task)"
          @toggle="store.changeStep(task.id, step.id, 'toggle')"
        />
        <span class="step-title" :class="{ done: step.done }">{{
          step.title
        }}</span>
        <div v-if="!task.group && !task.trashed" class="step-tools">
          <el-button
            text
            :aria-label="'编辑子项 ' + step.title"
            @click="start(step)"
            ><Edit
          /></el-button>
          <el-button
            text
            :aria-label="'删除子项 ' + step.title"
            @click="store.changeStep(task.id, step.id, 'remove')"
            ><Delete
          /></el-button>
        </div>
      </div>
      <div v-else class="step-editor" @keydown.esc="editing = undefined">
        <el-input
          ref="editor"
          v-model="draft"
          aria-label="子项名称"
          placeholder="输入子项名称"
          @keydown.enter="onEnter"
        />
        <el-button link type="primary" :disabled="!draft.trim()" @click="save"
          >保存</el-button
        >
        <el-button link @click="editing = undefined">取消</el-button>
      </div>
    </template>
    <el-button
      v-if="!task.group && !task.trashed && !editing"
      link
      type="primary"
      class="add-step"
      @click="start()"
      ><Plus />添加子项</el-button
    >
  </section>
</template>
<style scoped lang="scss">
.step-tools :deep(svg),
.add-step :deep(svg) {
  width: 16px;
  height: 16px;
}

.subtasks {
  display: flex;
  flex-direction: column;
  gap: 12px;
  align-items: flex-start;
}

.step,
.step-editor {
  display: flex;
  gap: 10px;
  align-items: center;
  width: 100%;
  min-height: 28px;
  font-size: 14px;

  .step-title {
    flex: 1;
    min-width: 0;
  }
}

.done {
  color: #9298a5;
}

.step-tools {
  display: flex;
  opacity: 0;

  .el-button {
    width: 24px;
    height: 24px;
    padding: 0;
    margin: 0;
    color: #9298a5;
  }

  .el-button:hover {
    color: #2372f7;
  }

  .el-button:last-child:hover {
    color: #f56c6c;
  }
}

.step:hover .step-tools,
.step:focus-within .step-tools {
  opacity: 1;
}

.add-step.el-button {
  height: 16px;
  padding: 0;
  font-size: 13px;
  font-weight: 400;
}

.step-editor .el-button {
  margin: 0;
}
</style>
