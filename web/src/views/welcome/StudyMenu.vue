<script setup lang="ts">
import SecondaryMenuFrame from "@/components/SecondaryMenuFrame.vue";
import Calendar from "~icons/lucide/calendar-days";
import Bell from "~icons/lucide/bell";
import Settings from "~icons/lucide/settings";
import Chart from "~icons/lucide/presentation";
import User from "~icons/lucide/user";
import Grid from "~icons/lucide/grid-3x3";
import Folder from "~icons/lucide/folder";
import { adminPages } from "@/router/adminPages";
defineProps<{ admin?: boolean }>();
const icons = [Chart, User, Grid, Folder, Bell, Chart, Settings];
const adminLinks = adminPages.map((page, i) => ({ ...page, icon: icons[i] }));
const links = [
  { path: "/statistics", text: "学习统计", icon: Chart },
  { path: "/calendar", text: "学习日历", icon: Calendar },
  { path: "/announcements", text: "系统公告", icon: Bell },
  { path: "/settings", text: "个人设置", icon: Settings }
];
</script>
<template>
  <SecondaryMenuFrame
    ><aside>
      <h2>{{ admin ? "管理后台" : "学序" }}</h2>
      <p>{{ admin ? "系统管理员" : "学习空间" }}</p>
      <el-menu router :default-active="$route.path"
        ><el-menu-item
          v-for="link in admin ? adminLinks : links"
          :key="link.path"
          :index="link.path"
          ><component :is="link.icon" />{{ link.text }}</el-menu-item
        ></el-menu
      >
    </aside></SecondaryMenuFrame
  >
</template>
<style scoped lang="scss">
aside {
  flex: none;
  width: 236px;
  padding: 12px;
  background: #f5f6fb;

  h2 {
    font-size: 17px;
    font-weight: 700;
    line-height: 20px;
  }

  p {
    padding: 8px 0;
    font-size: 12px;
    line-height: 14px;
    color: #858c99;
    border-bottom: 1px solid #eaecf1;
  }

  .el-menu {
    display: grid;
    gap: 8px;
    margin-top: 8px;
    background: transparent;
    border: 0;
  }

  .el-menu-item {
    gap: 10px;
    height: 36px;
    padding: 0 10px !important;
    color: #202329;
    border-radius: 7px;
  }

  .is-active {
    font-weight: 700;
    background: #e1e7fc;
  }

  svg {
    width: 17px;
    height: 17px;
  }
}

svg :deep(*) {
  stroke-width: 1.75;
}
</style>
