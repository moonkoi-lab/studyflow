<script setup lang="ts">
import { ref, watch } from "vue";
import type { DropdownInstance } from "element-plus";
import { onKeyStroke } from "@vueuse/core";
import More from "~icons/lucide/ellipsis";
import Eye from "~icons/lucide/eye";
import Edit from "~icons/lucide/square-pen";
import Calendar from "~icons/lucide/calendar-days";
import Folder from "~icons/lucide/folder";
import Tag from "~icons/lucide/tag";
import Trash from "~icons/lucide/trash-2";
import Restore from "~icons/lucide/rotate-ccw";
import Chart from "~icons/lucide/presentation";
import {
  actionsFor,
  actionLabels,
  type Task,
  type TaskAction
} from "@/store/taskModel";

defineProps<{ task: Task }>();
defineEmits<{ command: [action: TaskAction] }>();
const opened = ref(false);
const dropdown = ref<DropdownInstance>();
// 鼠标打开时焦点可能仍在触发按钮上。
watch(opened, (visible, _, onCleanup) => {
  if (visible)
    onCleanup(onKeyStroke("Escape", () => dropdown.value?.handleClose()));
});
const icons = {
  view: Eye,
  edit: Edit,
  date: Calendar,
  move: Folder,
  tags: Tag,
  remove: Trash,
  reopen: Restore,
  restore: Restore,
  purge: Trash,
  update: Chart
};
</script>
<template>
  <el-dropdown
    ref="dropdown"
    trigger="click"
    placement="bottom-end"
    :show-arrow="false"
    :popper-options="{
      modifiers: [{ name: 'offset', options: { offset: [0, 4] } }]
    }"
    popper-class="task-actions-pop"
    @visible-change="opened = $event"
    @command="$emit('command', $event)"
  >
    <el-button
      text
      class="task-actions"
      :class="{ opened }"
      :aria-label="task.title + '的更多操作'"
      @click.stop
    >
      <More aria-hidden="true" />
    </el-button>
    <template #dropdown>
      <el-dropdown-menu>
        <el-dropdown-item
          v-for="action in actionsFor(task)"
          :key="action"
          :command="action"
          :class="{ danger: action === 'remove' || action === 'purge' }"
        >
          <component :is="icons[action]" aria-hidden="true" />{{
            actionLabels[action]
          }}
        </el-dropdown-item>
      </el-dropdown-menu>
    </template>
  </el-dropdown>
</template>
<style lang="scss">
.task-actions.el-button {
  width: 28px;
  height: 28px;
  padding: 0;
  color: #646c7a;
  border-radius: 6px;

  &.opened,
  &.is-text:hover {
    color: #2372f7;
    background: #eef2ff;
  }
}

.task-actions.el-button svg,
.task-actions-pop svg {
  width: 16px;
  height: 16px;

  * {
    stroke-width: 1.75;
  }
}

.task-actions-pop.el-popper {
  width: 190px;
  overflow: hidden;
  border: 1px solid #e6eaf2;
  border-radius: 8px;
  box-shadow: 0 4px 8px rgb(31 41 64 / 12%);

  .el-dropdown-menu {
    margin: 5px;
  }

  .el-dropdown-menu__item {
    gap: 10px;
    height: 34px;
    padding: 0 10px;
    font-size: 14px;
    color: #20232a;
    border-radius: 5px;

    &:focus {
      color: #2372f7;
      background: #eef2ff;
    }

    &.danger {
      height: 35px;
      color: #f56c6c;
      border-top: 1px solid #eaecf1;
      border-radius: 0;
    }

    &.danger:focus {
      background: #fef0f0;
    }
  }
}
</style>
