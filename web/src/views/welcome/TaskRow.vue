<script setup lang="ts">
import TaskCheckbox from "./TaskCheckbox.vue";

import {
  canToggle,
  dateLabel,
  progress,
  type Task,
  type TaskAction
} from "@/store/taskModel";
import TaskActionMenu from "./TaskActionMenu.vue";
defineProps<{
  task: Task;
  selected: boolean;
  listName: string;
  today: string;
}>();
defineEmits<{ select: []; toggle: []; command: [action: TaskAction] }>();
</script>
<template>
  <li class="task-row" :class="{ selected }" @click="$emit('select')">
    <TaskCheckbox
      :checked="progress(task) === 100"
      :label="'切换完成状态：' + task.title"
      :disabled="!canToggle(task)"
      @toggle="$emit('toggle')"
    />
    <el-button
      text
      class="task-text"
      :aria-pressed="selected"
      @click.stop="$emit('select')"
    >
      <span class="task-name">{{ task.title }}</span>
      <span class="task-meta"
        >{{ listName
        }}<template v-if="task.due">
          · {{ dateLabel(task.due, today) }}</template
        ></span
      >
    </el-button>
    <span class="percent" :class="{ done: progress(task) === 100 }"
      >{{ Math.round(progress(task)) }}%</span
    >
    <div class="actions" @click.stop>
      <TaskActionMenu :task="task" @command="$emit('command', $event)" />
    </div>
  </li>
</template>
<style scoped lang="scss">
.task-row {
  display: grid;
  grid-template-columns: 18px minmax(0, 1fr) 64px 28px;
  gap: 10px;
  align-items: center;
  height: 50px;
  padding: 0 10px;
  cursor: pointer;
  border-radius: 7px;

  &:hover {
    background: #f5f6fb;
  }

  &.selected {
    background: #eef2ff;
  }

  &.selected .task-name {
    font-weight: 700;
  }
}

.task-text.el-button {
  justify-content: flex-start;
  width: 100%;
  min-width: 0;
  height: 100%;
  padding: 0;
  margin: 0;
  font-size: 14px;
  font-weight: 400;
  color: #202329;
  background: transparent;
  border: 0;

  :deep(> span) {
    display: grid;
    gap: 2px;
    align-content: start;
    width: 100%;
    height: 38px;
    text-align: left;
  }
}

.task-name,
.task-meta {
  overflow: hidden;
  text-overflow: ellipsis;
  line-height: 1.3;
  white-space: nowrap;
}

.task-meta {
  font-size: 11px;
  color: #9298a5;
}

.percent {
  font-size: 12px;
  font-weight: 700;
  color: #2372f7;

  &.done {
    color: #27916b;
  }
}

.actions {
  display: flex;
}
</style>
