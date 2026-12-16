<script setup lang="ts">
import { computed, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useUserStoreHook } from "@/store/modules/user";
import PrimaryNavigation from "./index.vue";
import { primaryNavigationItems, canAccessNavigation } from "./navigation";

import TaskMenu from "@/components/TaskMenu/index.vue";
import { createTaskMenuMock } from "@/mocks/taskMenu";
import { ElMessage } from "element-plus";
const taskMenuData = createTaskMenuMock();
const taskItems = [
  ...taskMenuData.shortcuts,
  ...taskMenuData.sections.flatMap(section => section.items),
  ...taskMenuData.archive
];
const taskSelection = computed(() =>
  typeof route.query.task === "string" &&
  taskItems.some(item => item.id === route.query.task)
    ? route.query.task
    : "all"
);
const route = useRoute();
const router = useRouter();
const userStore = useUserStoreHook();
const items = computed(() =>
  primaryNavigationItems.filter(item =>
    canAccessNavigation(item, userStore.roles)
  )
);
const activePath = computed(() => route.meta.activePath ?? route.path);
const user = computed(() => ({
  name: userStore.nickname || userStore.username || "学习者",
  avatar: userStore.avatar,
  // mock-group-leader 仅用于本轮演示，不是最终平台角色或小组授权。
  roleLabel: userStore.roles.includes("admin")
    ? "系统管理员"
    : userStore.roles.includes("mock-group-leader")
      ? "小组组长"
      : "普通学习者"
}));

watch(
  () => userStore.roles,
  roles => {
    if (route.meta.roles && !canAccessNavigation(route.meta, roles)) {
      router.replace("/welcome");
    }
  }
);
</script>

<template>
  <div class="studyflow-workspace">
    <PrimaryNavigation
      :items="items"
      :user="user"
      :active-path="activePath"
      @navigate="router.push($event)"
      @refresh="router.go(0)"
      @logout="userStore.logOut()"
    />
    <TaskMenu
      v-if="route.path === '/welcome'"
      :data="taskMenuData"
      :active="taskSelection"
      @select="router.push({ path: '/welcome', query: { task: $event } })"
      @action="
        (action, section) =>
          ElMessage.info(`${section}${action}功能将在后续阶段实现`)
      "
    />
    <main class="studyflow-workspace__content">
      <router-view />
    </main>
  </div>
</template>

<style scoped lang="scss">
.studyflow-workspace {
  display: flex;
  width: 100%;
  height: 100dvh;
  min-height: 430px;
  background: white;

  &__content {
    flex: 1;
    min-width: 0;
    overflow: auto;
  }
}
</style>
