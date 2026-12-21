<script setup lang="ts">
import { computed, nextTick, reactive, ref } from "vue";
import { ElMessage, type FormInstance } from "element-plus";
import Plus from "~icons/lucide/plus";
import Trash from "~icons/lucide/trash-2";
import Chevron from "~icons/lucide/chevron-down";
import { useTaskStore } from "@/store/modules/tasks";
import type { Task } from "@/store/taskModel";
import TaskDialog from "./TaskDialog.vue";
import TaskCheckbox from "./TaskCheckbox.vue";
const props = defineProps<{
  task?: Task;
  groupId?: string;
  view: string;
  initialTitle?: string;
  initialDue?: string;
}>();
const emit = defineEmits<{ close: []; created: [] }>();
const store = useTaskStore();
const assignee = ref("");
const members = computed(() =>
  store.groups.find(g => g.id === props.groupId)?.members.filter(m => m.enabled)
);
// 保存打开表单时的版本，不能用刷新后的版本覆盖其他窗口的新内容。
const version = props.task?.version;
const draft = reactive(store.draftFor(props.view, props.task));
if (!props.task && props.initialDue) draft.due = props.initialDue;
if (!props.task) draft.title = props.initialTitle ?? "";
const form = ref<FormInstance>();
const expanded = ref(false);
const stepsPanel = ref<HTMLElement>();
const tagNames = computed(() => store.tags.map(t => store.tagName(t.title)));
function expand() {
  expanded.value = !expanded.value;
  if (expanded.value)
    nextTick(() => stepsPanel.value?.scrollIntoView({ block: "nearest" }));
}
function append() {
  draft.steps.push({ id: crypto.randomUUID(), title: "", done: false });
  nextTick(() => {
    const fields = stepsPanel.value?.querySelectorAll<HTMLInputElement>(
      ".step-draft .el-input__inner"
    );
    fields?.[fields.length - 1]?.focus();
  });
}
const titleRule = {
  required: true,
  whitespace: true,
  message: "请输入任务名称",
  trigger: "blur"
};
async function submit() {
  if (draft.steps.some(step => !step.title.trim())) expanded.value = true;
  await nextTick();
  if (!(await form.value?.validate().catch(() => false))) return false;
  if (props.groupId) {
    const error = await store.assign(props.groupId, assignee.value, draft);
    if (error) {
      ElMessage.warning(assignee.value ? error : "请选择负责人");
      return false;
    }
    ElMessage.success("分配成功");
    return true;
  }
  if (!(await store.saveTask(draft, props.view, props.task?.id, version))) {
    ElMessage.warning("请检查任务内容及操作权限");
    return false;
  }
  if (!props.task) emit("created");
  return true;
}
</script>
<template>
  <TaskDialog
    :title="groupId ? '分配小组任务' : task ? '编辑学习任务' : '新建学习任务'"
    :confirm-text="groupId ? '分配任务' : task ? '保存' : '创建任务'"
    :submit="submit"
    @close="emit('close')"
  >
    <el-form
      ref="form"
      :model="draft"
      label-position="top"
      hide-required-asterisk
      scroll-to-error
      @submit.prevent
    >
      <el-form-item label="任务名称" prop="title" :rules="[titleRule]">
        <el-input
          v-model="draft.title"
          :placeholder="groupId ? '请输入任务名称' : '请输入学习任务名称'"
        />
      </el-form-item>
      <el-form-item v-if="groupId" label="负责人"
        ><el-select v-model="assignee" placeholder="请选择本组成员"
          ><el-option
            v-for="m in members"
            :key="m.id"
            :value="m.id"
            :label="m.name" /></el-select
      ></el-form-item>
      <el-form-item
        v-if="!groupId || expanded"
        label="任务类别"
        prop="categoryId"
      >
        <el-select
          v-model="draft.categoryId"
          clearable
          placeholder="请选择系统任务类别"
        >
          <el-option
            v-for="category in store.categories.filter(
              c => c.enabled || c.id === task?.categoryId
            )"
            :key="category.id"
            :value="category.id"
            :label="category.title"
          />
        </el-select>
      </el-form-item>
      <el-form-item
        v-if="!groupId"
        label="学习清单"
        prop="listId"
        class="personal-list"
      >
        <el-select
          v-model="draft.listId"
          clearable
          placeholder="请选择学习清单（默认收集箱）"
        >
          <el-option label="收集箱" value="inbox" />
          <el-option
            v-for="list in store.lists"
            :key="list.id"
            :value="list.id"
            :label="list.title"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="截止日期" prop="due">
        <div class="deadline">
          <el-date-picker
            v-model="draft.due"
            type="date"
            value-format="YYYY-MM-DD"
            format="YYYY-MM-DD"
            placeholder="请选择日期"
            :editable="false"
            @clear="draft.time = ''"
          />
          <el-time-picker
            v-if="draft.due"
            v-model="draft.time"
            aria-label="截止时间"
            format="HH:mm"
            value-format="HH:mm"
            placeholder="请选择时间"
            :editable="false"
          />
        </div>
      </el-form-item>
      <el-form-item
        v-if="!groupId"
        label="标签"
        prop="tagNames"
        :rules="[
          {
            validator: () =>
              draft.tagNames.every(name => !!store.tagName(name)),
            message: '请输入有效的标签名称',
            trigger: 'change'
          }
        ]"
      >
        <el-select
          v-model="draft.tagNames"
          multiple
          filterable
          allow-create
          default-first-option
          collapse-tags
          collapse-tags-tooltip
          :max-collapse-tags="2"
          placeholder="选择或新建标签"
        >
          <el-option
            v-for="name in tagNames"
            :key="name"
            :label="name"
            :value="name"
          />
        </el-select>
      </el-form-item>
      <el-form-item prop="description" label="任务说明">
        <template #label
          >{{ groupId ? "任务要求" : "任务说明"
          }}<el-button
            link
            type="primary"
            class="toggle-steps"
            :aria-expanded="expanded"
            @click.prevent="expand"
            >{{ groupId ? "类别及学习子项" : "学习子项"
            }}{{ draft.steps.length ? "（" + draft.steps.length + "）" : ""
            }}<Chevron :class="{ expanded }" /></el-button
        ></template>
        <el-input
          v-model="draft.description"
          aria-label="任务说明"
          :placeholder="groupId ? '请填写学习内容及完成标准' : '请输入学习内容'"
        />
      </el-form-item>
      <section
        v-if="expanded"
        ref="stepsPanel"
        class="step-drafts"
        aria-label="学习子项"
      >
        <el-form-item
          v-for="(step, index) in draft.steps"
          :key="step.id"
          :prop="'steps.' + index + '.title'"
          :rules="[{ ...titleRule, message: '请输入子项名称或移除空行' }]"
        >
          <div class="step-draft">
            <TaskCheckbox
              v-if="!groupId"
              :checked="step.done"
              :label="'完成子项 ' + (index + 1)"
              @toggle="step.done = !step.done"
            />
            <el-input
              v-model="step.title"
              :aria-label="'子项名称 ' + (index + 1)"
              placeholder="输入子项名称"
            />
            <el-button
              text
              :aria-label="'移除子项 ' + (index + 1)"
              @click="draft.steps.splice(index, 1)"
              ><Trash
            /></el-button>
          </div>
        </el-form-item>
        <el-button link type="primary" @click="append"
          ><Plus />添加子项</el-button
        >
      </section>
    </el-form>
  </TaskDialog>
</template>
<style scoped lang="scss">
.personal-list :deep(.el-form-item__label) {
  font-weight: 400;
}

.deadline,
.step-draft {
  display: flex;
  gap: 10px;
  align-items: center;
}

.deadline :deep(.el-date-editor) {
  flex: 1;
  min-width: 0;
}

.deadline :deep(.el-date-editor + .el-date-editor) {
  flex: 0 0 36%;
}

.step-drafts {
  display: grid;
  gap: 8px;
  justify-items: start;

  .el-form-item {
    width: 100%;
  }
}

.toggle-steps.el-button,
.step-drafts .el-button {
  padding: 0;
  font-size: 13px;
  font-weight: 400;

  :deep(svg) {
    width: 16px;
    height: 16px;
  }

  :deep(svg *) {
    stroke-width: 1.75;
  }
}

.expanded {
  transform: rotate(180deg);
}

.step-draft .el-button {
  width: 28px;
  color: #9298a5;
}
</style>
