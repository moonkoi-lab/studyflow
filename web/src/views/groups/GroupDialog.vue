<script setup lang="ts">
import { candidates } from "@/api/tasks";
import { watch, ref, reactive } from "vue";
import { ElMessage, type FormInstance } from "element-plus";
import TaskDialog from "../welcome/TaskDialog.vue";
import { useTaskStore } from "@/store/modules/tasks";
const props = defineProps<{ mode: "create" | "join" | "add"; id: string }>();
defineEmits<{ close: [] }>();
const store = useTaskStore();
const form = ref<FormInstance>();
const draft = reactive({
  name: "",
  description: "",
  code: "",
  search: "",
  ids: [] as string[]
});
const labels = {
  create: ["创建学习小组", "创建小组"],
  join: ["加入学习小组", "加入小组"],
  add: ["添加小组成员", "确认添加"]
};
const users = ref<Awaited<ReturnType<typeof candidates>>>([]);
const loading = ref(false);
watch(
  () => draft.search,
  (keyword, _, cleanup) => {
    if (props.mode !== "add") return;
    let active = true;
    loading.value = true;
    const timer = setTimeout(async () => {
      try {
        const rows = await candidates(props.id, keyword.trim());
        if (active) users.value = rows;
      } catch {
        if (active) {
          users.value = [];
          ElMessage.error("获取候选成员失败");
        }
      } finally {
        if (active) loading.value = false;
      }
    }, 200);
    cleanup(() => {
      active = false;
      clearTimeout(timer);
    });
  },
  { immediate: true }
);
function required(message: string) {
  return { required: true, whitespace: true, message, trigger: "blur" };
}
async function submit() {
  if (!(await form.value?.validate().catch(() => false))) return false;
  const error =
    props.mode === "create"
      ? await store.create(draft.name, draft.description)
      : props.mode === "join"
        ? await store.join(draft.code)
        : await store.addMembers(props.id, draft.ids);
  if (error) {
    ElMessage.warning(error);
    return false;
  }
  ElMessage.success(labels[props.mode][1] + "成功");
  return true;
}
</script>
<template>
  <TaskDialog
    :title="labels[mode][0]"
    :confirm-text="labels[mode][1]"
    :submit="submit"
    @close="$emit('close')"
  >
    <el-form
      ref="form"
      :model="draft"
      label-position="top"
      hide-required-asterisk
      @submit.prevent
    >
      <template v-if="mode === 'create'">
        <el-form-item
          label="小组名称"
          prop="name"
          :rules="required('请输入小组名称')"
          ><el-input v-model="draft.name" placeholder="请输入小组名称"
        /></el-form-item>
        <el-form-item label="小组简介"
          ><el-input
            v-model="draft.description"
            type="textarea"
            resize="none"
            placeholder="介绍小组学习目标"
        /></el-form-item>
        <p>创建成功后，你将成为该小组的组长。</p>
      </template>
      <template v-else-if="mode === 'join'">
        <el-form-item
          label="小组邀请码"
          prop="code"
          :rules="required('请输入邀请码')"
          ><el-input v-model="draft.code" placeholder="请输入邀请码"
        /></el-form-item>
        <p>请向学习小组的组长获取邀请码。</p>
      </template>
      <template v-else>
        <el-form-item label="搜索用户"
          ><el-input
            v-model="draft.search"
            placeholder="搜索用户名或昵称"
            clearable
        /></el-form-item>
        <el-checkbox-group v-model="draft.ids" v-loading="loading"
          ><el-checkbox v-for="u in users" :key="u.id" :value="u.id"
            >{{ u.name }}（{{ u.username }}）</el-checkbox
          >
          <p v-if="!users.length">暂无可添加用户</p></el-checkbox-group
        >
        <p>已选择 {{ draft.ids.length }} 位用户</p>
      </template>
    </el-form>
  </TaskDialog>
</template>
<style scoped>
p {
  font-size: 12px;
  color: #858c99;
}

.el-checkbox-group {
  display: grid;
  max-height: 200px;
  overflow: auto;
}

:deep(.el-textarea__inner) {
  height: 70px;
}

.el-checkbox {
  height: 48px;
  margin: 0;
  border-bottom: 1px solid #eaecf1;
}

:deep(.el-checkbox__inner) {
  width: 20px;
  height: 20px;
  border-radius: 5px;
}

:deep(.el-checkbox__inner::after) {
  top: 2px;
  left: 6px;
  width: 5px;
  height: 10px;
}
</style>
