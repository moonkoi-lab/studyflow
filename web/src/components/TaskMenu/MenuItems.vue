<script setup lang="ts">
import type { TaskMenuItem } from "./types";
defineProps<{ items: TaskMenuItem[]; active: string }>();
const emit = defineEmits<{ select: [id: string] }>();
const icon = (name: string) =>
  new URL(`../../assets/task-menu/${name}.svg`, import.meta.url).href;
</script>
<template>
  <el-menu
    :default-active="active"
    class="task-menu-items"
    @select="emit('select', $event)"
  >
    <el-menu-item
      v-for="item in items"
      :key="item.id"
      :index="item.id"
      :class="{ 'tag-item': !item.icon }"
      :aria-label="item.title"
      :aria-current="active === item.id ? 'page' : undefined"
      tabindex="0"
      @keydown.enter.prevent="emit('select', item.id)"
      @keydown.space.prevent="emit('select', item.id)"
    >
      <img
        v-if="item.icon"
        :src="icon(item.icon)"
        width="17"
        height="17"
        alt=""
      />
      <span
        v-if="item.color"
        class="color-dot"
        :style="{ background: item.color }"
      />
      <span class="item-title">{{ item.title }}</span
      ><span v-if="item.count" class="count">{{ item.count }}</span>
    </el-menu-item>
  </el-menu>
</template>
<style scoped lang="scss">
.task-menu-items {
  --el-menu-base-level-padding: 10px;

  display: flex;
  flex-direction: column;
  gap: 7px;
  padding: 0 5px;
  background: transparent;
  border: 0;

  :deep(.el-menu-item) {
    display: flex;
    gap: 10px;
    height: 36px;
    padding: 10px;
    line-height: 17px;
    color: #202329;
    border-radius: 8px;

    &:hover {
      background: #eff0f6;
    }

    &.is-active {
      padding: 10px;
      font-weight: 700;
      background: #e1e7fc;
    }

    &:focus-visible {
      outline: 2px solid #2372f7;
      outline-offset: -2px;
    }
  }

  :deep(.el-menu-item.tag-item) {
    padding: 0 5px;
    font-size: 13px;
    color: #9298a5;
  }

  img {
    flex-shrink: 0;
  }

  .item-title {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .count {
    margin-left: auto;
    font-size: 12px;
    font-weight: 400;
    color: #9298a5;
  }

  .color-dot {
    flex: 0 0 6px;
    height: 6px;
    border-radius: 50%;
  }
}
</style>
