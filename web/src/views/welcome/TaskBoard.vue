<script setup lang="ts">
import Fold from "~icons/lucide/panel-left-close";
import Expand from "~icons/lucide/panel-left-open";
import { useTaskStore } from "@/store/modules/tasks";
defineProps<{ title: string; subtitle: string }>();
const store = useTaskStore();
</script>
<template>
  <section class="task-board">
    <header>
      <el-button
        text
        :aria-label="store.collapsed ? '展开任务菜单' : '折叠任务菜单'"
        :aria-expanded="!store.collapsed"
        @click="store.collapsed = !store.collapsed"
        ><component :is="store.collapsed ? Expand : Fold"
      /></el-button>
      <h1>{{ title }}</h1>
      <span>{{ subtitle }}</span
      ><slot name="tools" />
    </header>
    <slot />
  </section>
</template>
<style lang="scss">
.task-board {
  --el-color-primary: #2372f7;
  --el-text-color-placeholder: #7c879a;

  display: flex;
  flex-direction: column;
  gap: 16px;
  height: 100%;
  padding: 24px;
  overflow: auto;
  font-family: "Noto Sans SC", "PingFang SC", sans-serif;
  color: #202329;

  > header {
    display: flex;
    flex: none;
    gap: 10px;
    align-items: center;
    height: 40px;
    font-size: 12px;
    color: #858c99;

    h1 {
      font-size: 21px;
      font-weight: 700;
      color: #202329;
    }

    .el-button {
      width: 18px;
      height: 18px;
      padding: 0;
      color: #202329;
    }

    svg {
      width: 18px;
      height: 18px;
    }
  }

  > header svg *,
  .board-tools svg * {
    stroke-width: 1.75;
  }

  .board-tools {
    display: flex;
    gap: 10px;
    align-items: center;
    min-height: 38px;

    .el-button {
      width: 86px;
      height: 36px;
      margin: 0;
      font-size: 12px;
      font-weight: 700;
    }

    .el-button:not(.el-button--primary) {
      color: #2372f7;
    }

    .el-button--primary {
      width: 124px;
    }

    svg {
      width: 16px;
      height: 16px;
      margin-right: 3px;
    }
  }

  .el-table {
    --el-table-header-bg-color: #f5f6fb;
    --el-table-header-text-color: #858c99;
    --el-table-text-color: #202329;
    --el-table-border-color: #eaecf1;
    --el-table-row-hover-bg-color: #f5f6fb;

    flex: 1;
    min-height: 180px;
    font-size: 13px;

    .el-table__inner-wrapper::before {
      display: none;
    }

    th.el-table__cell {
      height: 40px;
      padding: 0;
      font-size: 12px;
      border: none;
    }

    th:first-child {
      border-radius: 4px 0 0 4px;
    }

    th:last-child {
      border-radius: 0 4px 4px 0;
    }

    td.el-table__cell {
      height: 84px;
      padding: 0;
    }

    .cell {
      padding: 0 12px;
      line-height: 20px;
      word-break: break-word;
    }

    td:first-child .cell {
      font-weight: 700;
    }
  }
}
</style>
