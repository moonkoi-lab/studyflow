<script setup lang="ts">
import Close from "~icons/lucide/x";
import {
  canToggle,
  progress,
  type Task,
  type TaskAction
} from "@/store/taskModel";
import TaskDetail from "./TaskDetail.vue";
import TaskCheckbox from "./TaskCheckbox.vue";
import TaskActionMenu from "./TaskActionMenu.vue";
defineProps<{ task: Task; compact?: boolean }>();
defineEmits<{ close: []; toggle: []; command: [action: TaskAction] }>();
</script>
<template>
  <el-dialog
    :model-value="true"
    append-to-body
    align-center
    :width="compact ? '560px' : '600px'"
    title="任务详情"
    class="detail-dialog"
    modal-class="task-dialog-mask"
    :show-close="false"
    @close="$emit('close')"
  >
    <template #header="{ titleId }">
      <TaskCheckbox
        v-if="canToggle(task)"
        :checked="progress(task) === 100"
        label="切换任务完成状态"
        @toggle="$emit('toggle')"
      />
      <h2 :id="titleId">{{ compact ? task.title : "任务详情" }}</h2>
      <TaskActionMenu
        v-if="!compact"
        :task="task"
        @command="$emit('command', $event)"
      />
      <el-button text aria-label="关闭任务详情" @click="$emit('close')"
        ><Close
      /></el-button>
    </template>
    <TaskDetail :compact="compact" :task="task" />
  </el-dialog>
</template>
<style lang="scss">
.detail-dialog.el-dialog {
  --el-color-primary: #2372f7;

  max-width: calc(100vw - 32px);
  padding: 24px;
  font-family: "Noto Sans SC", "PingFang SC", sans-serif;
  color: #202329;
  border-radius: var(--studyflow-dialog-radius);
  box-shadow: none;

  .el-dialog__header {
    display: flex;
    gap: 10px;
    align-items: center;
    padding: 0 0 12px;
    border-bottom: 1px solid #eaecf1;

    h2 {
      flex: 1;
      font-size: 19px;
      font-weight: 700;
      line-height: 34px;
    }

    > .el-button {
      width: 24px;
      height: 24px;
      padding: 0;
      color: #909399;

      svg {
        width: 16px;
        height: 16px;
      }

      path {
        stroke-width: 1.75;
      }
    }
  }

  .el-dialog__body {
    padding: 0;
    color: inherit;
  }

  .task-detail {
    max-height: calc(100dvh - 128px);
    padding: 14px 0 0;
    border: 0;
  }
}
</style>
