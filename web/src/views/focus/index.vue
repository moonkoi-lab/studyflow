<script setup lang="ts">
import { computed } from "vue";
import FocusCollection from "./FocusCollection.vue";
import { storeToRefs } from "pinia";
import { useFocusStore, formatFocusTime } from "@/store/modules/focus";

const focus = useFocusStore();
const {
  data,
  busy,
  failed,
  elapsed,
  remaining,
  progress,
  active,
  today,
  session
} = storeToRefs(focus);
const { submit, sync } = focus;
const durations = [25, 50, 90] as const;
const state = computed(() => session.value?.state ?? "ENDED");

const labels = {
  RUNNING: "专注中",
  PAUSED: "已暂停",
  COMPLETED: "专注完成",
  ENDED: "准备专注"
};
</script>
<template>
  <section v-loading="!data && !failed" class="focus">
    <header>
      <h1>专注</h1>
      <span v-if="data"
        >今日专注 <strong>{{ Math.floor(today / 60000) }} 分钟</strong></span
      >
    </header>
    <template v-if="data">
      <div class="timer" :class="state">
        <strong>{{ labels[state] }}</strong>
        <div role="timer" :class="{ placeholder: state === 'ENDED' }">
          {{ state === "ENDED" ? "准备开始" : remaining }}
        </div>
        <span v-if="active"
          >{{ session.minutes }} 分钟专注 &nbsp;·&nbsp; 已专注
          {{ formatFocusTime(elapsed) }}</span
        >
        <span v-else-if="state === 'COMPLETED'"
          >本次完成 {{ session.minutes }} 分钟专注，收获
          {{ session.earned }} 个学士帽</span
        >
        <span v-else>选择时长，即刻开始专注</span>
        <el-progress
          v-if="state !== 'ENDED'"
          :percentage="progress"
          :show-text="false"
          color="#2372F7"
        />
        <div class="actions">
          <el-button v-if="failed" @click="sync">重新同步</el-button>
          <template v-else-if="active">
            <el-button
              type="primary"
              :disabled="busy"
              @click="submit(state === 'RUNNING' ? 'pause' : 'resume')"
              >{{ state === "RUNNING" ? "暂停" : "继续专注" }}</el-button
            >
            <el-button :disabled="busy" @click="submit('end')"
              >结束专注</el-button
            >
          </template>
          <template v-else
            ><el-button
              v-for="n in durations"
              :key="n"
              :disabled="busy"
              @click="submit(n)"
              >{{ n }} 分钟</el-button
            ></template
          >
        </div>
      </div>
      <FocusCollection
        :completed-id="state === 'COMPLETED' ? session?.id : undefined"
        :rewards="data.rewards"
        :total="data.total"
      />
    </template>
    <el-button v-else-if="failed" @click="sync">重新加载</el-button>
  </section>
</template>
<style scoped lang="scss">
.focus {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 100%;
  padding: 24px;
  font:
    14px/20px "StudyFlow Focus",
    "Noto Sans SC",
    sans-serif;
  color: #8391a3;
  background: white;

  header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 40px;
  }

  h1 {
    font-size: 21px;
    font-weight: 700;
    color: #20242a;
  }

  header strong {
    margin-left: 5px;
    font-size: 16px;
    color: #2372f7;
  }
}

.timer {
  display: flex;
  flex-direction: column;
  gap: 16px;
  align-items: center;
  justify-content: center;
  height: 300px;

  [role="timer"] {
    font-size: 96px;
    font-weight: 700;
    font-variant-numeric: tabular-nums;
    line-height: 112px;
    color: #20242a;

    &.placeholder {
      font-size: 44px;
      letter-spacing: 4px;
    }
  }

  &.RUNNING strong,
  &.COMPLETED strong,
  &.COMPLETED [role="timer"] {
    color: #2372f7;
  }

  .el-progress {
    --el-fill-color-light: #e5eaf2;

    width: min(360px, 100%);
  }
}

.actions {
  display: flex;
  gap: 12px;
  align-items: center;
  height: 40px;

  .el-button {
    --el-button-text-color: #2372f7;

    width: 124px;
    height: 36px;
    margin: 0;
    font-family: inherit;
    font-size: 12px;
    font-weight: 700;
  }

  .el-button--primary {
    color: white;
    background: #2372f7;
    border-color: #2372f7;
  }

  .RUNNING &,
  .PAUSED & {
    .el-button {
      width: 144px;
    }
  }
}
</style>
