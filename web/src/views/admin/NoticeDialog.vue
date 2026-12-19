<script setup lang="ts">
import { onScopeDispose, reactive, ref } from "vue";
import type { FormInstance } from "element-plus";
import type { Announcement } from "@/mocks/announcements";
import { useAdmin } from "@/store/admin";
import { useUserStore } from "@/store/modules/user";
import TaskDialog from "../welcome/TaskDialog.vue";
const props = defineProps<{ notice?: Announcement }>();
const emit = defineEmits<{ close: []; published: [] }>();
const user = useUserStore();
const actor = user.username;
let closed = false;
onScopeDispose(() => {
  closed = true;
});
const { publish } = useAdmin();
const form = ref<FormInstance>();
const draft = reactive({
  title: "",
  body: "",
  status: "published",
  ...props.notice
});
async function submit() {
  if (!(await form.value?.validate().catch(() => false))) return false;
  if (props.notice) return false;
  // 模拟请求延迟，关闭弹窗或切换账号后放弃本次写入。
  await new Promise(resolve => setTimeout(resolve, 250));
  if (closed || user.username !== actor) return false;
  if (!publish(draft.title, draft.body)) return false;
  emit("published");
  return true;
}
</script>
<template>
  <TaskDialog
    class="notice-dialog"
    :title="notice ? '编辑系统公告' : '发布系统公告'"
    :confirm-text="notice ? '保存' : '发布公告'"
    :disabled="!!notice"
    :submit="submit"
    @close="emit('close')"
  >
    <el-form
      ref="form"
      :model="draft"
      label-position="top"
      hide-required-asterisk
      @submit.prevent
    >
      <el-form-item
        label="公告标题"
        prop="title"
        :rules="{ required: true, whitespace: true, message: '请输入公告标题' }"
        ><el-input v-model="draft.title" placeholder="请输入公告标题"
      /></el-form-item>
      <el-form-item
        label="公告内容"
        prop="body"
        :rules="{ required: true, whitespace: true, message: '请输入公告正文' }"
        ><el-input
          v-model="draft.body"
          type="textarea"
          :autosize="{ minRows: 1, maxRows: 7 }"
          resize="none"
          placeholder="请输入公告正文"
      /></el-form-item>
      <el-form-item label="发布状态"
        ><el-select v-model="draft.status" :disabled="!!notice"
          ><el-option
            value="published"
            :label="notice ? '已发布' : '立即发布'" /><el-option
            v-if="notice"
            value="withdrawn"
            label="已下线" /></el-select
      ></el-form-item>
    </el-form>
    <p v-if="notice">编辑规则待确认，暂不可保存。</p>
  </TaskDialog>
</template>
<style lang="scss">
.notice-dialog.el-dialog {
  --field-gap: 14px;

  .el-form-item__label {
    margin-bottom: 10px !important;
    font-weight: 700;
  }

  .el-textarea__inner {
    padding: 7px 12px;
    line-height: 22px;
  }
}
</style>
