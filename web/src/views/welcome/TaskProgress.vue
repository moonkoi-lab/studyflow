<script setup lang="ts">
import { computed, ref } from "vue";
import TaskProgressDialog from "./TaskProgressDialog.vue";
import { canToggle, progress, type Task } from "@/store/taskModel";

const props = defineProps<{ task: Task }>();

const value = computed(() => progress(props.task));
const editing = ref(false);
function openProgress() {
  if (canToggle(props.task)) editing.value = true;
}
defineExpose({ openProgress });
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
    <TaskProgressDialog
      v-if="editing"
      :feedback="!!task.group"
      :task="task"
      @close="editing = false"
    />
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
</style>
