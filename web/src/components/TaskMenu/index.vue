<script setup lang="ts">
import { ref } from "vue";
import ChevronRight from "~icons/lucide/chevron-right";
import MenuItems from "./MenuItems.vue";
import type { TaskMenuData } from "./types";
defineProps<{ data: TaskMenuData; active: string }>();
const emit = defineEmits<{
  select: [id: string];
  action: [action: string, section: string];
}>();
const collapsed = ref<Record<string, boolean>>({});
</script>
<template>
  <nav class="task-menu" aria-label="二级任务菜单">
    <MenuItems
      :items="data.shortcuts"
      :active="active"
      @select="emit('select', $event)"
    />
    <div class="divider" />
    <section
      v-for="section in data.sections"
      :key="section.id"
      class="task-section"
    >
      <header>
        <el-button
          text
          :aria-expanded="!collapsed[section.id]"
          :aria-controls="`task-section-${section.id}`"
          @click="collapsed[section.id] = !collapsed[section.id]"
          ><ChevronRight
            class="section-chevron"
            :class="{ 'is-expanded': !collapsed[section.id] }"
            aria-hidden="true"
          />
          {{ section.title }}</el-button
        >
        <template v-if="section.id !== 'filters'">
          <el-button
            text
            :aria-label="`新建${section.title}`"
            @click="emit('action', '新建', section.title)"
            >＋</el-button
          >
          <el-dropdown
            trigger="click"
            @command="emit('action', $event, section.title)"
            ><el-button text :aria-label="`管理${section.title}`">···</el-button
            ><template #dropdown
              ><el-dropdown-menu
                ><el-dropdown-item command="编辑">编辑</el-dropdown-item
                ><el-dropdown-item command="删除"
                  >删除</el-dropdown-item
                ></el-dropdown-menu
              ></template
            ></el-dropdown
          >
        </template>
      </header>
      <div
        :id="`task-section-${section.id}`"
        class="section-content"
        :class="{ 'is-collapsed': collapsed[section.id] }"
        :inert="!!collapsed[section.id]"
        :aria-hidden="!!collapsed[section.id]"
      >
        <div class="section-content__inner">
          <MenuItems
            v-if="section.items.length"
            :items="section.items"
            :active="active"
            @select="emit('select', $event)"
          />
          <p v-else class="description">{{ section.description }}</p>
        </div>
      </div>
    </section>
    <div class="divider" />
    <MenuItems
      :items="data.archive"
      :active="active"
      @select="emit('select', $event)"
    />
  </nav>
</template>
<style scoped lang="scss">
.task-menu {
  display: flex;
  flex: 0 0 236px;
  flex-direction: column;
  gap: 7px;
  width: 236px;
  height: 100%;
  padding: 12px;
  overflow: auto;
  font-family: "Noto Sans SC", "PingFang SC", sans-serif;
  background: #f5f6fb;

  @media (prefers-reduced-motion: reduce) {
    .section-content,
    .section-chevron {
      transition: none;
    }
  }

  .divider {
    flex-shrink: 0;
    height: 1px;
    background: #eaecf1;
  }

  .task-section {
    display: flex;
    flex-direction: column;
  }

  .section-content {
    display: grid;
    visibility: visible;
    grid-template-rows: 1fr;
    margin-top: 7px;
    opacity: 1;
    transition:
      grid-template-rows 200ms ease,
      margin-top 200ms ease,
      opacity 200ms ease,
      visibility 200ms;

    &.is-collapsed {
      visibility: hidden;
      grid-template-rows: 0fr;
      margin-top: 0;
      opacity: 0;
    }

    &__inner {
      min-height: 0;
      overflow: hidden;
    }
  }

  header {
    display: flex;
    align-items: center;
    min-height: 18px;
  }

  header :deep(.el-button) {
    height: 18px;
    padding: 0 3px;
    margin: 0;
    font-size: 12px;
    color: #a3a8b2;
  }

  header > :first-child {
    margin-right: auto;
  }

  .section-chevron {
    flex-shrink: 0;
    width: 16px;
    height: 16px;
    margin-right: 2px;
    color: currentcolor;
    stroke-width: 1.75;
    transition: transform 200ms ease;

    &.is-expanded {
      transform: rotate(90deg);
    }

    :deep(path) {
      stroke-width: inherit;
    }
  }

  .description {
    height: 48px;
    padding: 10px;
    font-size: 11px;
    line-height: 14px;
    color: #9ca2ad;
    background: #eff0f6;
    border-radius: 5px;
  }
}
</style>
