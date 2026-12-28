<script setup lang="ts">
import SecondaryMenuFrame from "@/components/SecondaryMenuFrame.vue";
import { useRoute, useRouter } from "vue-router";
import TaskMenu from "@/components/TaskMenu/index.vue";
import { useTaskStore } from "@/store/modules/tasks";
const tasks = useTaskStore();
const route = useRoute();
const router = useRouter();
</script>
<template>
  <SecondaryMenuFrame>
    <TaskMenu
      :data="tasks.menu"
      :active="tasks.currentItem(route.query.task).id"
      @select="router.push({ path: '/welcome', query: { task: $event } })"
      @action="
        (action, section) =>
          router.push({
            path: '/welcome',
            query: {
              task: 'manage',
              create: action === 'new' ? section : undefined
            }
          })
      "
    />
  </SecondaryMenuFrame>
</template>
