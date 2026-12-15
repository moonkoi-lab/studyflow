<script setup lang="ts">
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { loginRules } from "./utils/rule";
import { ref, reactive } from "vue";
import type { FormInstance } from "element-plus";
import { useLayout } from "@/layout/hooks/useLayout";
import { useUserStoreHook } from "@/store/modules/user";
import { initRouter, getTopMenu } from "@/router/utils";
import cap from "@/assets/login/studyflow/graduation-cap.svg?url";
import separator from "@/assets/login/studyflow/separator.svg?url";
import wordmark from "@/assets/login/studyflow/wordmark.svg?url";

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
    await router.push(getTopMenu(true).path);
    ElMessage.success("登录成功");
  } catch {
    ElMessage.error("登录失败，请稍后重试");
  } finally {
    loading.value = false;
  }
};

const onRegister = () => ElMessage.info("注册功能暂未开放");
</script>

<template>
  <div class="studyflow-login">
    <header class="login-header">
      <div class="login-logo" role="img" aria-label="学序 StudyFlow">
        <img class="logo-cap" :src="cap" alt="" />
        <img class="logo-separator" :src="separator" alt="" />
        <img class="logo-wordmark" :src="wordmark" alt="" />
      </div>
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
              aria-label="用户名 / 邮箱"
              placeholder="用户名 / 邮箱"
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
