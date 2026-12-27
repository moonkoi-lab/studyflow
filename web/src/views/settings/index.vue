<script setup lang="ts">
import { api, reportApi } from "@/api/modules";
import type { Profile } from "@/api/user";
import UserAvatar from "@/components/UserAvatar.vue";
import { reactive, ref, watch } from "vue";
import { ElMessage, type FormInstance } from "element-plus";
import { useUserStore } from "@/store/modules/user";
import StudyMenu from "../welcome/StudyMenu.vue";
import TaskBoard from "../welcome/TaskBoard.vue";
import Eye from "~icons/lucide/eye";
import Hidden from "~icons/lucide/eye-off";
import AvatarDialog from "./AvatarDialog.vue";
import { useRouter } from "vue-router";
const router = useRouter();
const user = useUserStore();
const editing = ref(false),
  basic = ref<FormInstance>(),
  security = ref<FormInstance>();
const draft = reactive({ name: "", email: "" });
const fields = [
  ["current", "当前密码", "请输入当前密码"],
  ["next", "新密码", "请输入新密码"],
  ["again", "确认新密码", "请再次输入新密码"]
] as const;
const visible = reactive({ current: false, next: false, again: false });
const password = reactive({ current: "", next: "", again: "" });
const busy = reactive({ basic: false, security: false });
watch(
  () => user.id,
  () => {
    editing.value = false;
    draft.name = user.profile.name;
    draft.email = user.profile.email;
    visible.current = visible.next = visible.again = false;
    password.current = password.next = password.again = "";
    basic.value?.clearValidate();
    security.value?.clearValidate();
  },
  { immediate: true }
);
async function save(kind: "basic" | "security") {
  const id = user.id;
  if (busy[kind]) return;
  busy[kind] = true;
  try {
    const form = kind === "basic" ? basic : security;
    if (!(await form.value?.validate().catch(() => false))) return;
    if (!id || id !== user.id) return;
    if (kind === "basic") {
      const profile = await api<Profile>(
        "me",
        "patch",
        { nickname: draft.name.trim(), email: draft.email.trim() },
        user.version
      );
      await user.applyProfile(profile);
      draft.name = user.profile.name;
      ElMessage.success("资料已保存");
    } else {
      await api(
        "me/password",
        "put",
        {
          currentPassword: password.current,
          newPassword: password.next,
          confirmPassword: password.again
        },
        user.version
      );
      user.clearSession();
      await router.replace("/login");
      visible.current = visible.next = visible.again = false;
      password.current = password.next = password.again = "";
      ElMessage.success("密码已修改，请重新登录");
    }
  } catch (error) {
    reportApi(error);
  } finally {
    busy[kind] = false;
  }
}
</script>
<template>
  <div class="settings">
    <StudyMenu :admin="$route.meta.activePath === '/admin'" /><TaskBoard
      title="个人设置"
      subtitle="管理个人资料及账户安全"
    >
      <div class="columns">
        <section>
          <h2>基本资料</h2>
          <p>管理头像、昵称及个人联系信息</p>
          <div class="photo">
            <UserAvatar :size="72" :src="user.profile.avatar">{{
              user.profile.name.slice(0, 1)
            }}</UserAvatar>
            <div>
              <el-button @click="editing = true">更换头像</el-button>
              <p>支持 JPG、PNG 图片</p>
            </div>
          </div>
          <el-form
            ref="basic"
            :model="draft"
            label-position="top"
            hide-required-asterisk
            @submit.prevent="save('basic')"
          >
            <el-form-item
              ><template #label>用户名<small>注册后不可修改</small></template
              ><el-input :model-value="user.username" disabled readonly
            /></el-form-item>
            <el-form-item
              label="昵称"
              prop="name"
              :rules="{
                required: true,
                whitespace: true,
                message: '请输入昵称'
              }"
              ><el-input v-model="draft.name" placeholder="请输入昵称"
            /></el-form-item>
            <el-form-item
              label="邮箱"
              prop="email"
              :rules="{
                required: true,
                type: 'email',
                message: '请输入有效邮箱地址'
              }"
              ><el-input
                v-model.trim="draft.email"
                placeholder="请输入邮箱地址"
            /></el-form-item>
            <el-form-item
              ><template #label
                >账户角色<small>角色不可自行修改</small></template
              ><el-input :model-value="user.roleLabel" disabled readonly
            /></el-form-item>
            <el-button type="primary" native-type="submit" :loading="busy.basic"
              >保存资料</el-button
            ></el-form
          >
        </section>
        <section>
          <h2>账户安全</h2>
          <p>修改登录密码，保护账户安全</p>
          <el-form
            ref="security"
            :model="password"
            label-position="top"
            hide-required-asterisk
            @submit.prevent="save('security')"
          >
            <el-form-item
              v-for="[key, label, hint] in fields"
              :key="key"
              :label="label"
              :prop="key"
              :rules="[
                {
                  required: true,
                  whitespace: true,
                  message: hint,
                  trigger: 'blur'
                },
                {
                  validator: () =>
                    key === 'next'
                      ? password.next.length >= 8
                      : key !== 'again' || password.next === password.again,
                  message:
                    key === 'next' ? '密码至少 8 位' : '两次输入的密码不一致',
                  trigger: 'blur'
                }
              ]"
              ><el-input
                v-model="password[key]"
                :type="visible[key] ? 'text' : 'password'"
                :autocomplete="
                  key === 'current' ? 'current-password' : 'new-password'
                "
                :placeholder="hint"
                ><template #suffix
                  ><el-button
                    class="eye"
                    link
                    :aria-label="(visible[key] ? '隐藏' : '显示') + label"
                    @click="visible[key] = !visible[key]"
                    ><component
                      :is="
                        visible[key] ? Eye : Hidden
                      " /></el-button></template></el-input
            ></el-form-item>
            <el-button
              native-type="submit"
              type="primary"
              :loading="busy.security"
              >修改密码</el-button
            >
            <p>修改密码与保存个人资料相互独立。</p></el-form
          >
        </section>
      </div> </TaskBoard
    ><AvatarDialog v-if="editing" @close="editing = false" />
  </div>
</template>
<style scoped lang="scss">
.settings {
  display: flex;
  height: 100%;
}

.task-board {
  flex: 1;
  min-width: 0;
}

.columns {
  display: grid;
  grid-template-columns: 0.98fr 1fr;
  gap: 16px;
  align-items: start;
}

section {
  min-height: 420px;
  padding: 24px;
  border: 1px solid #e6eaf2;
  border-radius: 10px;
}

section:first-child {
  min-height: 536px;
}

h2 {
  font-size: 18px;
  font-weight: 700;
  line-height: 24px;
}

small,
p {
  font-size: 12px;
  line-height: 16px;
  color: #858c99;
}

h2 + p {
  margin-top: 6px;
}

small {
  margin-left: auto;
  font-weight: 400;
}

.photo {
  display: flex;
  gap: 16px;
  align-items: center;
  margin: 14px 0 18px;
}

.photo p {
  margin-top: 6px;
}

.el-button {
  width: 108px;
  height: 36px;
  font-size: 12px;
  font-weight: 700;
}

.photo .el-button {
  width: 100px;
  color: #2372f7;
}

.el-form {
  display: grid;
  gap: 16px;
  margin-top: 18px;
}

.el-form-item {
  margin: 0;
}

.eye.el-button {
  width: 18px;
  height: 24px;
  color: #858c99;
}

.eye svg {
  width: 16px;
  height: 16px;
}

.eye :deep(svg *) {
  stroke-width: 1.75;
}

:deep(.el-form-item__label) {
  display: flex !important;
  width: 100%;
  margin-bottom: 4px !important;
  font-weight: 400;
  line-height: 16px;
  color: #202329;
}

.el-input {
  --el-disabled-bg-color: #f5f7fa;
  --el-disabled-text-color: #858c99;

  height: 36px;
}

@media (width <= 940px) {
  .columns {
    grid-template-columns: 1fr;
  }
}
</style>
