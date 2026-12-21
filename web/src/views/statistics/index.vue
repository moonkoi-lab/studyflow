<script setup lang="ts">
import { ref, computed, watch } from "vue";
import dayjs from "dayjs";
import StudyMenu from "../welcome/StudyMenu.vue";
import TaskBoard from "../welcome/TaskBoard.vue";
import StatisticsCards from "./StatisticsCards.vue";
import StudyChart from "./StudyChart.vue";
import { api, reportApi } from "@/api/modules";
import { chartData, type Personal } from "./statistics";
import { useTaskStore } from "@/store/modules/tasks";
const store = useTaskStore();
const period = ref(7);
const loading = ref(false),
  failed = ref(false);
const stats = ref(
  chartData({
    total: 0,
    active: 0,
    pending: 0,
    done: 0,
    rate: 0,
    trend: [],
    lists: []
  })
);
watch(
  [period, () => store.today],
  async ([days], _, cleanup) => {
    let active = true;
    cleanup(() => {
      active = false;
    });
    loading.value = true;
    try {
      const data = await api<Personal>("statistics/me", "get", { days });
      if (active) {
        stats.value = chartData(data);
        failed.value = false;
      }
    } catch (e) {
      if (active) {
        failed.value = true;
        reportApi(e);
      }
    } finally {
      if (active) loading.value = false;
    }
  },
  { immediate: true }
);
const cards = computed(() => {
  const { total, counts, percent } = stats.value;
  return [
    ["任务总数", total, "本周期"],
    ["已完成", counts.已完成, "完成任务数"],
    ["完成率", percent + "%", counts.已完成 + " / " + total],
    ["进行中", counts.进行中, "另有 " + counts.未开始 + " 项未开始"]
  ];
});
const trend = computed(() => ({
  animation: false,
  grid: { left: 0, right: 0, top: 28, bottom: 26, outerBoundsMode: "none" },
  tooltip: {
    trigger: "axis",
    confine: true,
    formatter: "{b}<br/>完成任务：{c} 项"
  },
  xAxis: {
    type: "category",
    data: stats.value.dates,
    axisTick: { show: false },
    axisLine: { show: false },
    axisLabel: {
      color: "#858c99",
      formatter: (date: string) => dayjs(date).format("M/D")
    }
  },
  yAxis: {
    type: "value",
    show: false,
    min: 0,
    max: Math.max(6, ...stats.value.trend) + 0.4
  },
  series: [
    {
      type: "bar",
      data: stats.value.trend,
      barMaxWidth: 30,
      itemStyle: { color: "#2372f7", borderRadius: 4 },
      label: {
        show: true,
        position: "top",
        distance: 8,
        color: "#858c99",
        fontSize: 12
      }
    }
  ]
}));
const distribution = computed(() => ({
  animation: false,
  grid: { left: 0, right: 0, top: 0, bottom: 0 },
  xAxis: { type: "value", show: false, max: stats.value.total || 1 },
  yAxis: { type: "category", show: false, data: ["任务状态"] },
  series: stats.value.states.map(s => ({
    type: "bar",
    stack: "status",
    barWidth: 22,
    data: [s.value],
    itemStyle: { color: s.color }
  }))
}));
</script>
<template>
  <div v-loading="loading" class="statistics">
    <StudyMenu /><TaskBoard title="学习统计" subtitle="掌握你的学习进度">
      <div class="period">
        <el-button
          v-for="n in [7, 30]"
          :key="n"
          :aria-pressed="period === n"
          @click="period = n"
          >最近{{ n }}天</el-button
        >
      </div>
      <template v-if="!failed"
        ><StatisticsCards :cards="cards" />
        <div class="middle">
          <article>
            <h2>最近{{ period }}天完成趋势</h2>
            <StudyChart
              class="trend"
              :option="trend"
              :aria-label="
                stats.dates
                  .map((d, i) => d + ' 完成 ' + stats.trend[i] + ' 项')
                  .join('，')
              "
            />
          </article>
          <article class="lists">
            <h2>学习清单完成率</h2>
            <p v-if="!stats.lists.length">暂无学习清单</p>
            <div
              v-for="list in stats.lists"
              :key="list.id"
              :title="list.title + ' ' + list.done + '/' + list.total"
            >
              <p>{{ list.title }}</p>
              <el-progress :percentage="list.percent" color="#2372f7" />
            </div>
          </article>
        </div>
        <article class="distribution">
          <div>
            <h2>任务状态分布</h2>
            <p>{{ stats.total }} 项学习任务</p>
            <strong>完成率 {{ stats.percent }}%</strong>
          </div>
          <div>
            <StudyChart
              :option="distribution"
              class="stack"
              aria-label="任务状态分布"
            />
            <div class="legend">
              <span v-for="state in stats.states" :key="state.name"
                ><i :style="{ background: state.color }" />{{ state.name }}
                {{ state.value }} 项（{{ state.share }}%）</span
              >
            </div>
            统计口径：未完成及最近
            {{ period }} 天完成的个人任务，不含已删除任务。
          </div>
        </article> </template
      ><el-empty v-else description="统计加载失败，请刷新重试"
    /></TaskBoard>
  </div>
</template>
<style scoped lang="scss">
.statistics {
  display: flex;
  height: 100%;
  font-family: "Noto Sans SC", "PingFang SC", sans-serif;
}

.task-board {
  flex: 1;
  min-width: 0;

  > * {
    flex: none;
  }
}

.period {
  display: flex;
  gap: 10px;
  align-items: center;
  height: 38px;

  .el-button {
    width: 92px;
    height: 28px;
    margin: 0;
    font-size: 12px;
    font-weight: 700;
    color: #7c879a;
    background: #f5f7fb;
    border: 0;
  }

  .el-button:last-child {
    width: 100px;
  }

  [aria-pressed="true"] {
    color: #2372f7;
    background: #eef1ff;
  }
}

article {
  min-width: 0;
  padding: 18px;
  background: #f5f6fb;
  border-radius: 8px;
}

h2 {
  font-size: 16px;
  font-weight: 700;
  line-height: 20px;
  color: #202329;
}

.middle {
  display: grid;
  grid-template-columns: 640fr 450fr;
  gap: 18px;
  height: 292px;
}

.trend {
  height: 220px;
  margin-top: 14px;
}

.lists {
  overflow: auto;

  p {
    margin: 15px 0;
    overflow: hidden;
    text-overflow: ellipsis;
    font-size: 13px;
    line-height: 16px;
    white-space: nowrap;
  }

  .el-progress {
    --el-fill-color-light: #e8ecf6;

    height: 22px;
  }

  :deep(.el-progress__text) {
    min-width: 46px;
    margin-left: 8px;
    font-size: 12px !important;
    font-weight: 700;
    color: #2372f7;
  }
}

.distribution {
  display: grid;
  grid-template-columns: 200px minmax(0, 1fr);
  gap: 24px;
  min-height: 164px;
  font-size: 12px;
  color: #646c7a;
  background: #f2f3f8;

  p {
    margin: 10px 0;
    font-size: 13px;
  }

  strong {
    font-size: 22px;
    color: #2372f7;
  }
}

.stack {
  height: 22px;
  overflow: hidden;
  background: #e6eaf2;
  border-radius: 5px;
}

.legend {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 26px;
  margin: 15px 0;
  font-size: 14px;
  line-height: 34px;
  color: #20232a;

  span {
    display: flex;
    gap: 8px;
    align-items: center;
    min-width: 180px;
  }

  i {
    width: 10px;
    height: 10px;
    border-radius: 2px;
  }
}

@media (width<980px) {
  .middle {
    grid-template-columns: 1fr;
    height: auto;

    article {
      height: 292px;
    }
  }

  .distribution {
    grid-template-columns: 1fr;
  }
}
</style>
