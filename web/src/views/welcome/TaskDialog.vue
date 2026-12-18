<script setup lang="ts">
import Close from "~icons/lucide/x";
import { ref } from "vue";
const props = defineProps<{
  title: string;
  confirmText: string;
  submit: () => Promise<boolean>;
  progress?: boolean;
  disabled?: boolean;
}>();
const emit = defineEmits<{ close: [] }>();
const busy = ref(false);
async function confirm() {
  if (props.disabled || busy.value) return;
  busy.value = true;
  try {
    if (await props.submit()) emit("close");
  } finally {
    busy.value = false;
  }
}
</script>
<template>
  <el-dialog
    :model-value="true"
    append-to-body
    align-center
    width="520px"
    class="task-dialog"
    :class="{ 'is-progress': progress }"
    modal-class="task-dialog-mask"
    :show-close="false"
    :title="title"
    :close-on-click-modal="false"
    @close="emit('close')"
  >
    <template #header="{ titleId }">
      <h2 :id="titleId">{{ title }}</h2>
      <el-button text aria-label="关闭" @click="emit('close')"
        ><Close
      /></el-button>
    </template>
    <slot />
    <template #footer>
      <el-button @click="emit('close')">取消</el-button>
      <el-button
        type="primary"
        :disabled="disabled"
        :loading="busy"
        @click="confirm"
        >{{ confirmText }}</el-button
      >
    </template>
  </el-dialog>
</template>
<style lang="scss">
.task-dialog-mask.el-overlay {
  background: rgb(31 38 56 / 24%);
}

.task-dialog.el-dialog {
  --el-color-primary: #2372f7;
  --el-text-color-placeholder: #7c879a;
  --el-text-color-regular: #7c879a;
  --field-gap: 10px;

  display: flex;
  flex-direction: column;
  max-width: calc(100vw - 32px);
  max-height: calc(100dvh - 32px);
  padding: 24px;
  font-family: "Noto Sans SC", "PingFang SC", sans-serif;
  color: #202329;
  border-radius: 10px;
  box-shadow: none;

  &.is-progress {
    --field-gap: 12px;
  }

  .el-dialog__header {
    display: flex;
    flex: none;
    align-items: center;
    justify-content: space-between;
    padding: 0 0 var(--field-gap);
    border-bottom: 1px solid #eaecf1;

    h2 {
      font-size: 19px;
      font-weight: 700;
      line-height: 34px;
    }

    .el-button {
      width: 16px;
      height: 16px;
      padding: 0;
      color: #909399;
    }

    svg {
      width: 16px;
      height: 16px;
    }

    path {
      stroke-width: 1.75;
    }
  }

  .el-dialog__body {
    min-height: 0;
    padding: var(--field-gap) 0;
    overflow-y: auto;
    overscroll-behavior: contain;
  }

  .el-form {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: var(--field-gap);
  }

  .el-form-item {
    display: block;
    margin: 0;
  }

  .el-form-item__label {
    display: flex;
    align-items: center;
    justify-content: space-between;
    width: 100%;
    height: 16px;
    padding: 0;
    margin: 0 0 var(--field-gap);
    font-size: 13px;
    font-weight: 700;
    line-height: 16px;
    color: #202329;
  }

  .el-form-item__content {
    display: block;
    line-height: normal;
  }

  .el-form-item__error {
    position: static;
    padding-top: 4px;
    line-height: 15px;
  }

  .el-input,
  .el-date-editor.el-input {
    width: 100%;
    height: 36px;
  }

  .el-input__wrapper,
  .el-select__wrapper {
    min-height: 36px;
    padding: 0 12px;
    border-radius: 4px;
  }

  .el-input__inner,
  .el-select__selected-item {
    font-size: 14px;
    text-align: left;
  }

  .el-date-editor .el-input__prefix {
    display: none;
  }

  .el-select__caret:not(.el-select__clear) {
    opacity: 0;
  }

  .el-select:hover .el-select__caret,
  .el-select:focus-within .el-select__caret {
    opacity: 1;
  }

  .el-select__placeholder.is-transparent {
    color: #7c879a;
  }

  .el-input.is-disabled .el-input__wrapper {
    background: #f2f3f8;
  }

  .el-input.is-disabled .el-input__inner {
    color: #7c879a;
    -webkit-text-fill-color: #7c879a;
  }

  .el-dialog__footer {
    display: flex;
    flex: none;
    align-items: center;
    justify-content: flex-end;
    height: 42px;
    padding: 0;

    .el-button {
      width: 96px;
      height: 36px;
      font-size: 12px;
      font-weight: 700;
      border-radius: 4px;
    }

    .el-button:first-child {
      width: 84px;
      color: #2372f7;
    }
  }
}
</style>
