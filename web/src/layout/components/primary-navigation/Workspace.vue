<script setup lang="ts">
import { computed, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useUserStoreHook } from "@/store/modules/user";
import PrimaryNavigation from "./index.vue";
import { primaryNavigationItems, canAccessNavigation } from "./navigation";

// 任务接口尚未接入，生产构建不加载开发用任务数据。
import { defineAsyncComponent } from "vue";
const WorkspaceTaskMenu = import.meta.env.DEV
  ? defineAsyncComponent(() => import("./WorkspaceTaskMenu.vue"))
  : null;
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
  ...userStore.profile,
  roleLabel: userStore.roleLabel
}));

watch(
  () => userStore.roles,
  roles => {
    if (
      userStore.id &&
      route.meta.roles &&
      !canAccessNavigation(route.meta, roles)
    ) {
      router.replace("/access-denied");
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
    <WorkspaceTaskMenu
      v-if="WorkspaceTaskMenu && ['/welcome', '/search'].includes(route.path)"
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
