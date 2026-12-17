<script setup lang="ts">
import { computed, ref, watch } from "vue";
import { ElMessage } from "element-plus";
import { canToggle, progress, type Task } from "@/store/taskModel";
import { useTaskStore } from "@/store/modules/tasks";
const props = defineProps<{ task: Task }>();
const store = useTaskStore();
const value = computed(() => progress(props.task));
const editing = ref(false);
const draft = ref<number>();
const note = ref("");
function openProgress() {
  if (!canToggle(props.task)) return;
  if (props.task.steps.length) {
    ElMessage.info("进度由学习子项自动计算，请勾选子项更新进度");
    return;
  }
  draft.value = value.value;
  note.value = "";
  editing.value = true;
}
defineExpose({ openProgress });
watch(
  () => [value.value, props.task.steps.length, props.task.trashed],
  () => (editing.value = false)
);
function save() {
  if (
    draft.value === undefined ||
    !Number.isInteger(draft.value) ||
    draft.value < 0 ||
    draft.value > 100
  )
    return ElMessage.warning("请输入 0 至 100 的整数");
  if (draft.value === value.value) return ElMessage.info("进度未变化");
  store.record(props.task.id, draft.value, note.value);
  editing.value = false;
}
</script>
<template>
  <section class="progress-section">
    <header>
      <h3>学习进度 · {{ value }}%</h3>
      <el-button
        v-if="canToggle(task)"
        link
        type="primary"
        @click="openProgress"
        >记录进度</el-button
      >
    </header>
    <el-progress
      :percentage="value"
      :show-text="false"
      :stroke-width="6"
      color="#2372f7"
    />
    <p v-if="task.steps.length">
      已完成 {{ task.steps.filter(step => step.done).length }} /
      {{ task.steps.length }} 个学习子项 · 自动计算
    </p>
    <p v-else>{{ canToggle(task) ? "手动记录进度" : "只读" }}</p>
    <el-form
      v-if="editing"
      class="inline-progress"
      @submit.prevent="save"
      @keydown.esc="editing = false"
    >
      <el-input-number
        v-model="draft"
        :min="0"
        :max="100"
        :precision="0"
        :controls="false"
        aria-label="当前进度"
        ><template #suffix>%</template></el-input-number
      >
      <el-input
        v-model="note"
        placeholder="进度说明（选填）"
        aria-label="进度说明"
      />
      <el-button @click="editing = false">取消</el-button>
      <el-button type="primary" native-type="submit">保存</el-button>
    </el-form>
  </section>
</template>
<style scoped lang="scss">
.progress-section {
  display: grid;
  gap: 12px;

  header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 22px;
  }

  h3 {
    font-size: 15px;
    font-weight: 700;
  }

  .el-button.is-link {
    padding: 0;
    font-size: 13px;
    font-weight: 400;
  }

  .el-progress {
    --el-fill-color-light: #e9edf5;

    width: min(396px, 100%);
  }

  p {
    font-size: 12px;
    line-height: 14px;
    color: #9298a5;
  }
}

.inline-progress {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;

  .el-input-number {
    width: 78px;
  }

  .el-input {
    flex: 1 0 120px;
  }

  .el-button {
    margin: 0;
  }
}
</style>
