<script setup lang="ts">
import Check from "~icons/lucide/check";
defineProps<{ checked: boolean; label: string; disabled?: boolean }>();
defineEmits<{ toggle: [] }>();
</script>
<template>
  <span class="task-check" @click.stop>
    <el-checkbox
      :model-value="checked"
      :aria-label="label"
      :disabled="disabled"
      @change="$emit('toggle')"
    />
    <Check v-if="checked" aria-hidden="true" />
  </span>
</template>
<style scoped lang="scss">
.task-check {
  position: relative;
  display: flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 28px;

  :deep(.el-checkbox) {
    --el-checkbox-input-width: 18px;
    --el-checkbox-input-height: 18px;
    --el-checkbox-border-radius: 5px;
    --el-checkbox-input-border: 1px solid #b6c1d5;
    --el-checkbox-checked-bg-color: #2372f7;
    --el-checkbox-checked-input-border-color: #2372f7;
    --el-checkbox-input-border-color-hover: #2372f7;

    height: 28px;

    .el-checkbox__inner {
      border-radius: 5px;
    }

    .el-checkbox__inner::after {
      display: none;
    }

    .is-checked .el-checkbox__inner {
      background: #2372f7;
      border-color: #2372f7;
    }
  }

  svg {
    position: absolute;
    z-index: 1;
    width: 12px;
    height: 12px;
    color: white;
    pointer-events: none;

    :deep(path) {
      stroke-width: 1.75;
    }
  }
}
</style>
