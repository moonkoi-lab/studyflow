<script setup lang="ts">
import { useMediaQuery } from "@vueuse/core";
const compact = useMediaQuery("(max-width: 1439px)");
import {
  dateLabel,
  progress,
  type Task,
  type TaskAction
} from "@/store/taskModel";
import { useTaskStore } from "@/store/modules/tasks";
import TaskActionMenu from "./TaskActionMenu.vue";
import TaskEmpty from "./TaskEmpty.vue";
defineProps<{ tasks: Task[]; assigned?: boolean }>();
defineEmits<{ command: [task: Task, action: TaskAction] }>();
const store = useTaskStore();
</script>
<template>
  <el-table
    class="task-table"
    :data="tasks"
    row-key="id"
    height="100%"
    @row-click="(task: Task) => $emit('command', task, 'view')"
  >
    <template #empty><TaskEmpty :can-add="false" /></template>
    <el-table-column label="任务" :min-width="compact ? 200 : 330"
      ><template #default="{ row }"
        ><el-button
          link
          class="task-link"
          @click.stop="$emit('command', row, 'view')"
          >{{ row.title }}</el-button
        ></template
      ></el-table-column
    >
    <el-table-column
      :label="assigned ? '所属小组' : '学习清单'"
      :min-width="compact ? 132 : 224"
      ><template #default="{ row }">{{
        !row.group && row.listId === "inbox" ? "未分类" : store.listName(row)
      }}</template></el-table-column
    >
    <el-table-column label="截止时间" :min-width="compact ? 130 : 174"
      ><template #default="{ row }"
        >{{ row.due ? dateLabel(row.due, store.today) : "未设置" }}
        {{ row.time }}</template
      ></el-table-column
    >
    <el-table-column label="进度" :min-width="compact ? 152 : 215"
      ><template #default="{ row }"
        ><el-progress :percentage="progress(row)" :stroke-width="6" /></template
    ></el-table-column>
    <el-table-column label="操作" :min-width="compact ? 70 : 165"
      ><template #default="{ row }"
        ><TaskActionMenu
          :task="row"
          @command="$emit('command', row, $event)" /></template
    ></el-table-column>
  </el-table>
</template>
<style scoped lang="scss">
.task-table {
  :deep(.el-table__row) {
    cursor: pointer;
  }

  .task-link {
    padding: 0;
    font: inherit;
    color: inherit;
    text-align: left;
    white-space: normal;
  }

  :deep(.el-progress) {
    --el-fill-color-light: #e8ecf6;

    width: min(157px, 100%);
  }

  :deep(.el-progress-bar) {
    flex: 1;
    max-width: 105px;
  }

  :deep(.el-progress__text) {
    min-width: 44px;
    margin-left: 8px;
    font-size: 12px !important;
    font-weight: 700;
    color: #2372f7;
  }

  :deep(.el-dropdown) {
    vertical-align: middle;
  }
}
</style>
