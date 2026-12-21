<script setup lang="ts">
import { computed, ref, watch } from "vue";
import { useRoute } from "vue-router";
import dayjs from "dayjs";
import StudyMenu from "../welcome/StudyMenu.vue";
import TaskBoard from "../welcome/TaskBoard.vue";
import StatisticsCards from "../statistics/StatisticsCards.vue";
import type { Platform } from "../statistics/statistics";

import { useUserStore } from "@/store/modules/user";
import { api, reportApi } from "@/api/modules";
import Maintenance from "./Maintenance.vue";
import Notices from "./Notices.vue";
import PlatformStats from "./PlatformStats.vue";
import Users from "./Users.vue";
const route = useRoute(),
  user = useUserStore();
const result = ref<Platform>(),
  loading = ref(false);
const recent = computed(() => result.value?.recentAnnouncements ?? []);
watch(
  () => route.name,
  async (name, _, cleanup) => {
    let active = true;
    cleanup(() => {
      active = false;
    });
    result.value = undefined;
    if (name !== "StudyAdmin" && name !== "AdminStatistics") {
      loading.value = false;
      return;
    }
    loading.value = true;
    try {
      const next = await api<Platform>(
        name === "StudyAdmin" ? "admin/overview" : "admin/statistics"
      );
      if (active) result.value = next;
    } catch (e) {
      if (active) reportApi(e);
    } finally {
      if (active) loading.value = false;
    }
  },
  { immediate: true }
);
const selected = ref("");
watch(
  () => route.path,
  () => (selected.value = "")
);
const detail = computed(() => recent.value.find(a => a.id === selected.value));
const cards = computed(() => {
  if (!result.value) return [];
  const { total, done, groupCount: groups, userCount, rate } = result.value;
  return [
    ["用户总数", userCount, "注册账号"],
    ["学习小组", groups, "有效小组"],
    ["任务总数", total, "全站任务"],
    ["任务完成率", rate + "%", "已完成 / 总数"]
  ];
});
</script>
<template>
  <div v-if="user.canAdmin" v-loading="loading" class="admin-space">
    <StudyMenu admin />
    <el-empty
      v-if="
        !loading &&
        !result &&
        ['StudyAdmin', 'AdminStatistics'].includes(String(route.name))
      "
      description="统计加载失败，请刷新重试"
    /><TaskBoard
      v-else-if="route.name === 'StudyAdmin'"
      title="系统概览"
      subtitle="管理员工作台"
    >
      <StatisticsCards :cards="cards" />
      <h2>近期系统公告</h2>
      <el-table :data="recent" row-key="id" empty-text="暂无系统公告">
        <el-table-column
          label="标题"
          prop="title"
          min-width="550"
          show-overflow-tooltip
        />
        <el-table-column label="发布时间" min-width="220"
          ><template #default="{ row }">{{
            dayjs(row.publishedAt).format("M月D日")
          }}</template></el-table-column
        >
        <el-table-column label="状态" min-width="180"
          ><template #default="{ row }"
            ><el-tag
              :type="row.status === 'PUBLISHED' ? 'primary' : 'warning'"
              >{{ row.status === "published" ? "已发布" : "已下线" }}</el-tag
            ></template
          ></el-table-column
        >
        <el-table-column label="操作" min-width="158"
          ><template #default="{ row }"
            ><el-button link type="primary" @click="selected = row.id"
              >查看</el-button
            ></template
          ></el-table-column
        >
      </el-table>
      <article v-if="detail">
        <h2>{{ detail.title }}</h2>
        <p>
          {{ dayjs(detail.publishedAt).format("YYYY年M月D日") }} ·
          {{ detail.publisher }}
        </p>
        {{ detail.body }}
      </article>
    </TaskBoard>
    <Users v-else-if="route.name === 'AdminUsers'" />
    <Maintenance
      v-else-if="
        route.name === 'AdminGroups' || route.name === 'AdminCategories'
      "
      :key="route.path"
      :group="route.name === 'AdminGroups'"
    /><PlatformStats
      v-else-if="route.name === 'AdminStatistics'"
      :totals="result"
    /><Notices v-else />
  </div>
</template>
<style lang="scss">
.admin-space {
  display: flex;
  height: 100%;

  .task-board {
    flex: 1;
    min-width: 0;
  }

  .task-board .el-table {
    flex: none;
    min-height: 0;
  }

  h2 {
    font-size: 16px;
    font-weight: 700;
    line-height: 20px;
  }

  .el-table .el-tag {
    width: 78px;
    height: 26px;
    font-size: 12px;
    font-weight: 700;
    color: #2372f7;
    background: #eef1ff;
    border: 0;
    border-radius: 4px;
  }

  .el-table .el-tag--warning {
    color: #b56509;
    background: #fff4e5;
  }

  .el-table .el-button {
    padding: 0;
    font-size: 13px;
  }

  .task-board > article {
    padding: 18px;
    font-size: 14px;
    overflow-wrap: anywhere;
    white-space: pre-wrap;
    background: #f5f6fb;
    border-radius: 8px;

    p {
      margin: 10px 0;
      font-size: 12px;
      color: #858c99;
    }
  }
}
</style>
