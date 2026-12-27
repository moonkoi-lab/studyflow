<script setup lang="ts">
import {
  computed,
  defineAsyncComponent,
  onMounted,
  onBeforeUnmount,
  watch
} from "vue";
import { useRoute, useRouter } from "vue-router";
import { useUserStoreHook } from "@/store/modules/user";
import PrimaryNavigation from "./index.vue";
import { primaryNavigationItems, canAccessNavigation } from "./navigation";

import WorkspaceTaskMenu from "./WorkspaceTaskMenu.vue";
import { useFocusStore } from "@/store/modules/focus";
const FocusIsland = defineAsyncComponent(() => import("./FocusIsland.vue"));
const focus = useFocusStore();
onMounted(focus.connect);
// 离开工作区（包括退出登录）销毁计时器和快照，下一账号重新向后端取数。
onBeforeUnmount(() => focus.$dispose());
const route = useRoute();
const router = useRouter();
const userStore = useUserStoreHook();
const activePath = computed(() => route.meta.activePath ?? route.path);
// 以路由决定当前界面，不写入角色或持久化偏好，允许两个标签页分别工作。
const inAdmin = computed(() => activePath.value === "/admin");
const items = computed(() =>
  primaryNavigationItems.filter(
    item =>
      (item.id === "admin") === inAdmin.value &&
      canAccessNavigation(item, userStore.roles)
  )
);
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
      :can-admin="userStore.canAdmin"
      :user="user"
      :active-path="activePath"
      @navigate="router.push($event)"
      @refresh="router.go(0)"
      @logout="userStore.logOut()"
    />
    <WorkspaceTaskMenu v-if="['/welcome', '/search'].includes(route.path)" />
    <FocusIsland
      v-if="
        userStore.id &&
        focus.active &&
        activePath !== '/focus' &&
        activePath !== '/admin'
      "
    />
    <main class="studyflow-workspace__content">
      <router-view />
    </main>
  </div>
</template>

<style scoped lang="scss">
@each $weight in 400, 700 {
  @font-face {
    font-family: "StudyFlow Focus";
    font-weight: $weight;
    src: url("@/assets/focus/noto-#{$weight}.ttf") format("truetype");
    font-display: swap;
  }
}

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
