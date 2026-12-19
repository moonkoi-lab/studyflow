<script setup lang="ts">
import { computed } from "vue";
import { useTaskStore } from "@/store/modules/tasks";
import TaskBoard from "../welcome/TaskBoard.vue";
import StatisticsCards from "../statistics/StatisticsCards.vue";
import { rate } from "../statistics/statistics";
const props = defineProps<{ users: number }>();
const store = useTaskStore();
const report = computed(() => {
  const totals = store.platformTotals;
  if (!totals) return;
  const { total, done, groups, counts, groupTotals } = totals;
  return {
    cards: [
      ["用户数量", props.users, "全部用户"],
      ["任务数量", total, "所有任务"],
      ["小组数量", groups, "有效小组"],
      ["完成率", rate(done, total) + "%", done + " / " + total]
    ],
    sections: [
      {
        title: "全站学习任务状态分布",
        rows: Object.entries(counts).map(([name, n]) => ({
          id: name,
          name,
          percent: rate(n, total)
        }))
      },
      {
        title: "小组任务完成率",
        rows: groupTotals.map(g => ({ ...g, percent: rate(g.done, g.total) }))
      }
    ]
  };
});
</script>
<template>
  <TaskBoard
    v-if="report"
    title="数据统计"
    subtitle="全站任务、用户与小组使用情况"
  >
    <StatisticsCards :cards="report.cards" />
    <div class="panels">
      <section v-for="section in report.sections" :key="section.title">
        <h2>{{ section.title }}</h2>
        <el-empty
          v-if="!section.rows.length"
          description="暂无有效小组"
          :image-size="60"
        />
        <div v-for="row in section.rows" :key="row.id" class="metric">
          <p :title="row.name">{{ row.name }}</p>
          <el-progress :percentage="row.percent" color="#2372f7" />
        </div>
      </section>
    </div>
  </TaskBoard>
</template>
<style scoped lang="scss">
.panels {
  display: grid;
  grid-template-columns: 600fr 490fr;
  gap: 18px;
}

.panels > section {
  min-width: 0;
  height: 320px;
  padding: 20px;
  overflow: auto;
  background: #f5f6fb;
  border-radius: 8px;
}

.metric {
  margin-top: 18px;
  font-size: 14px;
  line-height: 20px;
}

p {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.el-progress {
  --el-fill-color-light: #e7ebf5;

  max-width: 520px;
  margin-top: 27px;
  line-height: 18px;
}

.panels > section:last-child .el-progress {
  max-width: 410px;
  margin-top: 23px;
}

:deep(.el-progress__text) {
  min-width: 52px;
  margin-left: 8px;
  font-size: 12px !important;
  font-weight: 700;
  color: #2372f7;
}
</style>
