<script setup lang="ts">
import illustration from "@/assets/tasks-empty.svg?url";
defineProps<{ canAdd: boolean }>();
</script>
<template>
  <el-empty class="task-empty" :image="illustration" :image-size="168">
    <template #description
      ><h2>没有任务</h2>
      <p v-if="canAdd">点击输入框，添加你的学习任务</p></template
    >
  </el-empty>
</template>
<style scoped lang="scss">
.task-empty {
  height: min(540px, 100%);
  min-height: 252px;
  padding: 0;

  :deep(.el-empty__description) {
    margin-top: 12px;
  }

  h2 {
    font-size: 18px;
    font-weight: 700;
    line-height: 22px;
    color: #202329;
  }

  p {
    margin-top: 12px;
    font-size: 14px;
    line-height: 17px;
    color: #9298a5;
  }
}
</style>
