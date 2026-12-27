<script setup lang="ts">
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { loginRules } from "./utils/rule";
import { ref, reactive } from "vue";
import type { FormInstance } from "element-plus";
import { useLayout } from "@/layout/hooks/useLayout";
import { useUserStoreHook } from "@/store/modules/user";
import { initRouter, getTopMenu } from "@/router/utils";
import { isAxiosError } from "axios";
import Brand from "./Brand.vue";
defineOptions({ name: "Login" });

const router = useRouter();
const loading = ref(false);
const ruleFormRef = ref<FormInstance>();
const ruleForm = reactive({ username: "", password: "" });

const { initStorage } = useLayout();
initStorage();

const onLogin = async () => {
  if (!ruleFormRef.value || loading.value) return;
  loading.value = true;
  try {
    const valid = await ruleFormRef.value.validate().catch(() => false);
    if (!valid) return;
    const res = await useUserStoreHook().loginByUsername({
      username: ruleForm.username.trim(),
      password: ruleForm.password
    });
    if (!res.success) {
      ElMessage.error("登录失败，请检查账号和密码");
      return;
    }
    await initRouter();
    await router.push(
      useUserStoreHook().canAdmin ? "/admin" : getTopMenu(true).path
    );
    if (useUserStoreHook().id) ElMessage.success("登录成功");
  } catch (error) {
    const response = isAxiosError<{ code?: string }>(error)
      ? error.response
      : undefined;
    const status = response?.status;
    if (status === 401 && response.data?.code === "ACCOUNT_DISABLED") {
      ElMessage.error("账号已停用，请联系管理员");
      return;
    }
    ElMessage.error(
      status === 401
        ? "登录失败，请检查账号和密码"
        : status === 429
          ? "操作频繁，请稍后重试"
          : "登录失败，请稍后重试"
    );
  } finally {
    loading.value = false;
  }
};

const onRegister = () => router.push("/register");
</script>

<template>
  <div class="studyflow-login">
    <header class="login-header">
      <Brand />
      <div class="register-entry">
        <span>还没有账号？</span>
        <el-button class="register-button" type="primary" @click="onRegister">
          注册
        </el-button>
      </div>
    </header>

    <main class="login-main">
      <section class="login-card" aria-labelledby="login-title">
        <h1 id="login-title">登录</h1>
        <p class="login-subtitle">{{ " 学习进度管理系统" }}</p>
        <el-form
          ref="ruleFormRef"
          :model="ruleForm"
          :rules="loginRules"
          class="login-form"
          hide-required-asterisk
          @submit.prevent="onLogin"
        >
          <el-form-item prop="username">
            <el-input
              v-model="ruleForm.username"
              aria-label="用户名"
              placeholder="用户名"
              autocomplete="username"
              name="username"
            />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="ruleForm.password"
              aria-label="密码"
              type="password"
              placeholder="密码"
              autocomplete="current-password"
              name="password"
            />
          </el-form-item>
          <el-button
            class="login-submit"
            type="primary"
            native-type="submit"
            :loading="loading"
            :disabled="loading"
          >
            登录
          </el-button>
        </el-form>
      </section>
    </main>
  </div>
</template>

<style lang="scss" scoped>
@import url("@/style/login.scss");
</style>
