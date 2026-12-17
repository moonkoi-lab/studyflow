<script setup lang="ts">
import { activityTime, type ProgressRecord } from "@/store/taskModel";
defineProps<{ records: ProgressRecord[]; initialNote?: string }>();
</script>
<template>
  <div class="history">
    <p v-if="!records.length">暂无进度记录</p>
    <div v-for="(entry, i) in records" :key="i">
      <p>{{ activityTime(entry.at) }} · {{ entry.from }}% → {{ entry.to }}%</p>
      <p v-if="entry.note" class="note">{{ entry.note }}</p>
    </div>
    <p v-if="initialNote" class="note">初始进度说明 · {{ initialNote }}</p>
  </div>
</template>
<style scoped lang="scss">
.history {
  display: grid;
  gap: 12px;
  font-size: 12px;
  line-height: 16px;
  color: #9298a5;
}

.note {
  margin-top: 4px;
  font-size: 13px;
  color: #20232a;
}
</style>
