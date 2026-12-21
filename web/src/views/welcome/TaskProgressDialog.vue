<script setup lang="ts">
import { computed, ref, reactive } from "vue";
import { ElMessage, type FormInstance } from "element-plus";
import { useTaskStore } from "@/store/modules/tasks";
import { canToggle, progress, type Task } from "@/store/taskModel";
import TaskDialog from "./TaskDialog.vue";
const props = defineProps<{ task: Task; feedback?: boolean }>();
defineEmits<{ close: [] }>();
const store = useTaskStore();
const comment = ref("");
const form = ref<FormInstance>();
const automatic = computed(() => props.task.steps.length > 0);
const version = props.task.version;
const initial = progress(props.task);
const latest = props.task.history[0];
const oldNote =
  latest?.to === initial
    ? (latest.note ?? "")
    : (props.task.progressNote ?? "");
const noteEdited = ref(false);
const draft = reactive({ value: String(initial), note: oldNote });
const automaticText = computed(
  () =>
    progress(props.task) +
    "%（" +
    props.task.steps.filter(s => s.done).length +
    "/" +
    props.task.steps.length +
    " 子项，自动计算）"
);
async function submit() {
  if (!(await form.value?.validate().catch(() => false))) return false;
  const value = automatic.value ? progress(props.task) : Number(draft.value);
  const note = draft.note.trim();
  if (value === initial && note === oldNote) {
    if (comment.value.trim() && canToggle(props.task)) {
      return await store.comment(props.task.id, comment.value);
    }
    ElMessage.info(
      automatic.value
        ? "请勾选学习子项更新进度，或填写进度说明"
        : "进度和说明未变化"
    );
    return false;
  }
  if (!(await store.record(props.task.id, value, note, version))) {
    ElMessage.warning("任务状态已变化，请重新打开");
    return false;
  }
  if (
    comment.value.trim() &&
    !(await store.comment(props.task.id, comment.value))
  )
    ElMessage.warning("进度已保存，评论未发送，请在详情中重试");
  return true;
}
</script>
<template>
  <TaskDialog
    :title="feedback ? '任务进度反馈' : '更新学习进度'"
    :confirm-text="feedback ? '提交反馈' : '记录进度'"
    progress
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
      <el-form-item :label="feedback ? '任务名称' : '学习任务'"
        ><el-input :model-value="task.title" readonly
      /></el-form-item>
      <el-form-item
        :label="feedback ? '本人进度' : '当前进度'"
        prop="value"
        :rules="[
          {
            required: true,
            pattern: /^(?:100|[1-9]?\d)$/,
            message: '请输入 0 至 100 的整数',
            trigger: 'blur'
          }
        ]"
      >
        <el-input v-if="automatic" disabled :model-value="automaticText" />
        <el-input
          v-else
          v-model="draft.value"
          inputmode="numeric"
          @input="
            if (!noteEdited)
              draft.note = draft.value === String(initial) ? oldNote : '';
          "
          ><template #suffix>%</template></el-input
        >
      </el-form-item>
      <p class="progress-help">
        {{
          automatic
            ? "请勾选学习子项更新进度，百分比由系统自动计算。"
            : "无子项时可手动填写 0–100% 的整数。"
        }}
      </p>
      <el-form-item :label="feedback ? '进度反馈' : '进度说明'"
        ><el-input
          v-model="draft.note"
          placeholder="请输入进度说明（选填）"
          @input="noteEdited = true"
      /></el-form-item>
      <el-form-item v-if="feedback" label="任务评论"
        ><el-input v-model="comment" placeholder="请输入评论" /></el-form-item
    ></el-form>
  </TaskDialog>
</template>
<style scoped lang="scss">
.progress-help {
  font-size: 12px;
  line-height: 14px;
  color: #646c7a;
}
</style>
