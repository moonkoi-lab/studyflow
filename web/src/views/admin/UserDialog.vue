<script setup lang="ts">
import { reactive, ref } from "vue";
import { ElMessage, type FormInstance } from "element-plus";
import { saveUser, type ManagedUser } from "@/store/admin";
import { useUserStore } from "@/store/modules/user";
import { accountRules } from "../login/utils/accountRules";
import TaskDialog from "../welcome/TaskDialog.vue";
const props = defineProps<{ account?: ManagedUser }>();
const emit = defineEmits<{ close: []; saved: [] }>();
const user = useUserStore();

const form = ref<FormInstance>();
const draft = reactive<ManagedUser & { email: string; password: string }>({
  username: "",
  name: "",
  role: "LEARNER",
  enabled: true,
  ...props.account,
  email: "",
  password: ""
});
async function submit() {
  if (!(await form.value?.validate().catch(() => false))) return false;
  try {
    const success = await saveUser(
      { ...draft },
      props.account,
      props.account
        ? undefined
        : { email: draft.email, password: draft.password }
    );
    if (success) emit("saved");
    return success;
  } catch {
    ElMessage.error("保存失败，请重试");
    return false;
  }
}
</script>
<template>
  <TaskDialog
    class="admin-user-dialog"
    :title="account ? '编辑用户' : '新增用户'"
    confirm-text="保存"
    :submit="submit"
    @close="$emit('close')"
  >
    <el-form
      ref="form"
      :model="draft"
      :rules="account ? {} : accountRules"
      label-position="top"
      hide-required-asterisk
      @submit.prevent
    >
      <el-form-item prop="username" label="用户名"
        ><el-input
          v-model.trim="draft.username"
          :readonly="!!account"
          placeholder="请输入用户名"
      /></el-form-item>
      <el-form-item
        prop="name"
        label="昵称"
        :rules="{ required: true, whitespace: true, message: '请输入昵称' }"
        ><el-input v-model.trim="draft.name" placeholder="请输入昵称"
      /></el-form-item>
      <template v-if="!account">
        <el-form-item prop="email" label="邮箱"
          ><el-input v-model.trim="draft.email" placeholder="请输入邮箱"
        /></el-form-item>
        <el-form-item prop="password" label="初始密码"
          ><el-input
            v-model="draft.password"
            type="password"
            autocomplete="new-password"
            show-password
            placeholder="至少 8 位"
        /></el-form-item>
      </template>
      <el-form-item label="角色"
        ><el-select
          v-model="draft.role"
          :disabled="account?.username === user.username"
          ><el-option label="普通学习者" value="LEARNER" /><el-option
            label="系统管理员"
            value="ADMIN" /></el-select
      ></el-form-item>
      <el-form-item label="账号状态"
        ><el-select
          v-model="draft.enabled"
          :disabled="account?.username === user.username"
          ><el-option label="正常" :value="true" /><el-option
            label="停用"
            :value="false" /></el-select
      ></el-form-item> </el-form
  ></TaskDialog>
</template>
<style lang="scss">
.admin-user-dialog.el-dialog {
  --field-gap: 14px;

  .el-form-item__label {
    margin-bottom: 10px !important;
    font-weight: 700;
  }
}
</style>
