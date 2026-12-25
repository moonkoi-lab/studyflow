<script setup lang="ts">
import Close from "~icons/lucide/x";
import type { Task } from "@/store/taskModel";
const copy = {
  remove: [
    "删除学习任务",
    "确定删除",
    "删除后任务将移入垃圾桶，可在垃圾桶中恢复。",
    "删除任务"
  ],
  purge: [
    "永久删除学习任务",
    "确定永久删除",
    "永久删除后将无法恢复。",
    "永久删除"
  ],
  complete: [
    "完成学习任务",
    "确定完成",
    "还有未完成的子项，确认后将一并完成。",
    "完成任务"
  ]
};
defineProps<{ task: Task; kind: keyof typeof copy }>();
defineEmits<{ confirm: []; cancel: [] }>();
</script>
<template>
  <el-dialog
    :model-value="true"
    append-to-body
    align-center
    width="480px"
    class="task-confirm"
    modal-class="task-mask"
    :show-close="false"
    :title="copy[kind][0]"
    @close="$emit('cancel')"
  >
    <template #header="{ titleId }"
      ><h2 :id="titleId">{{ copy[kind][0] }}</h2>
      <el-button text aria-label="关闭" @click="$emit('cancel')"
        ><Close /></el-button
    ></template>
    <p>{{ copy[kind][1] }}「{{ task.title }}」吗？</p>
    <p class="hint">{{ copy[kind][2] }}</p>
    <template #footer>
      <el-button @click="$emit('cancel')">取消</el-button>
      <el-button
        :type="kind === 'complete' ? 'primary' : 'danger'"
        @click="$emit('confirm')"
        >{{ copy[kind][3] }}</el-button
      >
    </template>
  </el-dialog>
</template>
<style lang="scss">
.task-mask.el-overlay {
  background: rgb(21 29 42 / 24%);
}

.task-confirm.el-dialog {
  --el-color-primary: #2372f7;

  max-width: calc(100% - 32px);
  padding: 24px;
  color: #20232a;
  border-radius: var(--studyflow-dialog-radius);
  box-shadow: none;

  .el-dialog__header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 0 0 12px;
    border-bottom: 1px solid #e6eaf2;

    h2 {
      font-size: 20px;
      font-weight: 700;
      line-height: 24px;
    }

    .el-button {
      width: 16px;
      height: 16px;
      padding: 0;
      color: #909399;
    }

    svg {
      width: 16px;
      height: 16px;
    }

    path {
      stroke-width: 1.75;
    }
  }

  .el-dialog__body {
    display: grid;
    gap: 12px;
    padding: 12px 0;
    font-size: 14px;
    line-height: 17px;
    color: #20232a;
    overflow-wrap: anywhere;
  }

  .hint {
    font-size: 13px;
    line-height: 16px;
    color: #8491a3;
  }

  .el-dialog__footer {
    display: flex;
    justify-content: flex-end;
    padding: 0;

    .el-button {
      width: 108px;
      height: 36px;
      font-size: 12px;
      font-weight: 700;
    }

    .el-button:first-child {
      width: 84px;
      color: #2372f7;
    }
  }
}
</style>
