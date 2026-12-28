<script setup lang="ts">
import { useTaskStore } from "@/store/modules/tasks";
const tasks = useTaskStore();
</script>

<template>
  <div
    class="secondary-menu-frame"
    :class="{ 'is-collapsed': tasks.collapsed }"
    :inert="tasks.collapsed"
  >
    <slot />
  </div>
</template>

<style scoped lang="scss">
.secondary-menu-frame {
  // 仅改变外框宽度，内层菜单保持原宽并贴右，收起时向左滑出。
  display: flex;
  flex: none;
  justify-content: flex-end;
  width: 236px;
  overflow: hidden;

  @media (prefers-reduced-motion: no-preference) {
    transition: width 240ms cubic-bezier(0.4, 0, 0.2, 1);
  }

  &.is-collapsed {
    width: 0;
  }
}
</style>
