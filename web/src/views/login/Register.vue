<script setup lang="ts">
import { reactive, ref } from "vue";
import { useRouter } from "vue-router";
import { ElMessage, type FormInstance, type FormRules } from "element-plus";
import Brand from "./Brand.vue";
import { accountRules } from "./utils/accountRules";
import { registerUser } from "@/api/user";
import { isAxiosError } from "axios";
const router = useRouter();
const form = ref<FormInstance>(),
  busy = ref(false);
const data = reactive({ username: "", email: "", password: "", confirm: "" });
const rules: FormRules = {
  ...accountRules,
  confirm: [
    { required: true, message: "请确认密码" },
    {
      validator: (_, v) => v === data.password,
      message: "两次输入的密码不一致",
      trigger: "blur"
    }
  ]
};
async function submit() {
  if (busy.value) return;
  busy.value = true;
  try {
    if (!(await form.value?.validate().catch(() => false))) return;
    const { username, email, password } = data;
    await registerUser({
      username,
      email,
      password,
      confirmPassword: data.confirm
    });
    data.password = data.confirm = "";
    await router.replace("/login");
    ElMessage.success("注册成功，请使用用户名登录");
  } catch (error) {
    const status = isAxiosError(error) ? error.response?.status : 0;
    ElMessage.error(
      status === 409
        ? "用户名已存在"
        : status === 400
          ? "请检查注册信息"
          : "注册失败，请稍后重试"
    );
  } finally {
    busy.value = false;
  }
}
</script>
<template>
  <div class="studyflow-login registration">
    <header class="login-header">
      <Brand />
      <div class="register-entry">
        已有账号？<el-button :disabled="busy" @click="router.push('/login')"
          >登录</el-button
        >
      </div>
    </header>
    <main class="login-main">
      <section class="login-card">
        <h1>注册学序</h1>
        <p class="login-subtitle">创建账号，开始管理学习进度</p>
        <el-form
          ref="form"
          :model="data"
          :rules="rules"
          :disabled="busy"
          class="login-form"
          @submit.prevent="submit"
        >
          <el-form-item prop="username"
            ><el-input
              v-model.trim="data.username"
              autocomplete="username"
              placeholder="用户名"
          /></el-form-item>
          <el-form-item prop="email"
            ><el-input
              v-model.trim="data.email"
              autocomplete="email"
              placeholder="邮箱"
          /></el-form-item>
          <el-form-item prop="password"
            ><el-input
              v-model="data.password"
              type="password"
              show-password
              autocomplete="new-password"
              placeholder="密码（至少 8 位）"
          /></el-form-item>
          <el-form-item prop="confirm"
            ><el-input
              v-model="data.confirm"
              type="password"
              show-password
              autocomplete="new-password"
              placeholder="确认密码"
          /></el-form-item>
          <el-button
            class="login-submit"
            :loading="busy"
            native-type="submit"
            type="primary"
            >注册</el-button
          >
        </el-form>
      </section>
    </main>
  </div>
</template>
<style scoped lang="scss">
@import url("@/style/login.scss");

.registration {
  --el-text-color-placeholder: #7c879a;

  background: #f5f5f5;

  .login-header {
    padding-right: 6.5%;
  }

  .register-entry {
    margin: 0;
    color: #8491a3;
  }

  .el-button {
    height: 40px;
    font-size: 12px;
    font-weight: 700;
    border-radius: 4px;
  }

  .register-entry .el-button {
    width: 80px;
    color: #2372f7;
  }

  .login-main {
    padding-top: max(12px, calc(50vh - 316px));
  }

  .login-card {
    min-height: 432px;
    padding: 44px;
    background: white;
    border: 1px solid #e6eaf2;
    border-radius: 10px;

    &::before,
    &::after {
      display: none;
    }

    h1 {
      margin-bottom: 14px;
    }
  }

  .login-subtitle {
    margin-bottom: 14px;
    font-size: 13px;
    line-height: 16px;
    color: #8491a3;
  }

  .login-form :deep(.el-form-item) {
    margin-bottom: 14px;
  }

  .login-form :deep(.el-input__wrapper) {
    border-radius: 4px;
    box-shadow: inset 0 0 0 1px #dcdfe6;
  }

  .login-form :deep(.el-input__wrapper.is-focus) {
    box-shadow: inset 0 0 0 1px #2372f7;
  }
}
</style>
