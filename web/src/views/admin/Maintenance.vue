<script setup lang="ts">
import { computed, ref } from "vue";
import { ElMessage, ElMessageBox, type FormInstance } from "element-plus";
import Plus from "~icons/lucide/plus";
import TaskBoard from "../welcome/TaskBoard.vue";
import TaskDialog from "../welcome/TaskDialog.vue";
import type { MaintenanceDraft, MaintenanceRow, Account } from "@/store/admin";
import { allPages, api, reportApi, usePage } from "@/api/modules";
import { useUserStore } from "@/store/modules/user";
import { useTaskStore } from "@/store/modules/tasks";

const props = defineProps<{ group: boolean }>();
const store = useTaskStore();
const user = useUserStore();
const allowed = () => user.canAdmin;
const accounts = ref<Account[]>([]);
const keyword = ref(""),
  query = ref(""),
  size = 5;
const draft = ref<MaintenanceDraft>(),
  form = ref<FormInstance>(),
  viewId = ref("");
const path = () => (props.group ? "admin/groups" : "admin/categories");
const {
  page,
  total,
  rows: matches,
  loading,
  reload
} = usePage<MaintenanceRow>(path, () => ({ keyword: query.value }), size);
const detail = computed(() => matches.value.find(g => g.id === viewId.value));
const current = computed(() =>
  matches.value.find(g => g.id === draft.value?.id)
);
const candidates = computed(() =>
  accounts.value.filter(
    a =>
      a.enabled &&
      (!current.value || current.value.members.some(m => m.id === a.id))
  )
);
function search() {
  page.value = 1;
  query.value = keyword.value.trim().toLowerCase();
}
async function edit(row?: MaintenanceRow) {
  if (!allowed()) return;
  if (props.group) {
    try {
      accounts.value = await allPages<Account>("admin/users");
    } catch (e) {
      reportApi(e);
      return;
    }
  }
  draft.value = row
    ? {
        id: row.id,
        name: row.name,
        leader: row.leaderId,
        version: row.version,
        description: row.description ?? "",
        enabled: row.enabled
      }
    : { id: "", name: "", leader: "", description: "", enabled: true };
}
async function save(input: MaintenanceDraft) {
  if (!allowed()) return false;
  const old = matches.value.find(c => c.id === input.id);
  if (!props.group && old?.enabled && !input.enabled) {
    if (
      !(await ElMessageBox.confirm(
        "停用后新任务不能选择该类别，已有任务保留关联。",
        "确认停用类别？",
        { confirmButtonText: "停用", cancelButtonText: "取消" }
      ).catch(() => false))
    )
      return false;
  }
  if (!allowed()) return false;
  try {
    await api(
      path() + (input.id ? "/" + input.id : ""),
      input.id ? "patch" : "post",
      {
        name: input.name,
        description: input.description,
        enabled: input.enabled,
        ...(props.group ? { leaderId: input.leader } : {})
      },
      input.version
    );
    if (!input.id) page.value = 1;
    await reload();
    if (!props.group) await store.reload();
    ElMessage.success("保存成功");
    return true;
  } catch (e) {
    reportApi(e);
    return false;
  }
}
async function submit() {
  if (!(await form.value?.validate().catch(() => false)) || !draft.value)
    return false;
  const input = { ...draft.value };
  if (!(await save(input))) return false;
  if (!input.name.toLowerCase().includes(query.value)) {
    keyword.value = "";
    search();
  }
  return true;
}
</script>
<template>
  <TaskBoard
    :title="group ? '小组管理' : '任务类别'"
    :subtitle="group ? '维护全站学习小组' : '维护系统通用学习任务分类'"
  >
    <el-form class="board-tools" @submit.prevent="search">
      <el-input
        v-model="keyword"
        clearable
        :style="{ width: group ? '330px' : '300px' }"
        :placeholder="group ? '搜索小组名称' : '搜索类别'"
      />
      <el-button native-type="submit" type="primary">查询</el-button>
      <el-button type="primary" @click="edit()"
        ><Plus />{{ group ? "新建小组" : "新增类别" }}</el-button
      >
    </el-form>
    <el-table
      v-loading="loading"
      :data="matches"
      row-key="id"
      :empty-text="query ? '暂无匹配结果' : group ? '暂无小组' : '暂无类别'"
    >
      <el-table-column
        prop="name"
        :label="group ? '小组名称' : '类别名称'"
        :min-width="group ? 260 : 240"
        show-overflow-tooltip
      />
      <el-table-column
        :prop="group ? 'leaderName' : 'description'"
        :label="group ? '组长' : '说明'"
        :min-width="group ? 170 : 340"
        show-overflow-tooltip
      />
      <el-table-column v-if="group" label="成员数量" min-width="150"
        ><template #default="{ row }">{{
          row.members.length
        }}</template></el-table-column
      >
      <el-table-column
        prop="count"
        :label="group ? '任务数量' : '关联任务'"
        :min-width="group ? 150 : 160"
      />
      <el-table-column label="状态" :min-width="group ? 140 : 160"
        ><template #default="{ row }"
          ><el-tag :type="row.enabled ? 'primary' : 'warning'">{{
            row.enabled ? "正常" : "停用"
          }}</el-tag></template
        ></el-table-column
      >
      <el-table-column label="操作" :min-width="group ? 238 : 208"
        ><template #default="{ row }"
          ><el-button link type="primary" @click="edit(row)">编辑</el-button
          ><el-divider direction="vertical" /><el-button
            v-if="group"
            link
            type="primary"
            @click="allowed() && (viewId = row.id)"
            >查看</el-button
          ><el-button
            v-else
            link
            type="primary"
            @click="save({ ...row, enabled: !row.enabled })"
            >{{ row.enabled ? "停用" : "启用" }}</el-button
          ></template
        ></el-table-column
      >
    </el-table>
    <el-pagination
      v-model:current-page="page"
      hide-on-single-page
      small
      :total="total"
      :page-size="size"
      layout="total,prev,pager,next"
    />
    <TaskDialog
      v-if="draft"
      class="maintenance-dialog"
      :title="
        group
          ? draft.id
            ? '编辑小组'
            : '新建小组'
          : draft.id
            ? '编辑任务类别'
            : '新增任务类别'
      "
      confirm-text="保存"
      :submit="submit"
      @close="draft = undefined"
    >
      <el-form
        ref="form"
        :model="draft"
        label-position="top"
        hide-required-asterisk
        @submit.prevent
      >
        <el-form-item
          :label="group ? '小组名称' : '类别名称'"
          prop="name"
          :rules="{ required: true, whitespace: true, message: '请输入名称' }"
          ><el-input
            v-model.trim="draft.name"
            :placeholder="group ? '请输入小组名称' : '请输入类别名称'"
        /></el-form-item>
        <el-form-item
          v-if="group"
          label="组长"
          prop="leader"
          :rules="{ required: true, message: '请选择组长' }"
          ><el-select
            v-model="draft.leader"
            filterable
            placeholder="请选择组长"
          >
            <el-option
              v-if="
                current && !candidates.some(a => a.id === current?.leaderId)
              "
              disabled
              :label="current.leaderName"
              :value="current.leaderId"
            />
            <el-option
              v-for="a in candidates"
              :key="a.username"
              :value="a.id"
              :label="a.nickname"
              >{{ a.nickname }}（{{ a.username }}）</el-option
            >
          </el-select></el-form-item
        >
        <el-form-item :label="group ? '小组描述' : '类别说明'"
          ><el-input v-model="draft.description" placeholder="请输入说明"
        /></el-form-item>
        <el-form-item :label="group ? '状态' : '启用状态'"
          ><el-select v-model="draft.enabled"
            ><el-option label="正常" :value="true" /><el-option
              label="停用"
              :value="false" /></el-select
        ></el-form-item>
      </el-form>
    </TaskDialog>
    <el-dialog
      v-if="detail"
      :model-value="true"
      align-center
      width="520px"
      title="小组详情"
      append-to-body
      @close="viewId = ''"
    >
      <el-descriptions :column="1" border>
        <el-descriptions-item label="小组名称">{{
          detail.name
        }}</el-descriptions-item>
        <el-descriptions-item label="小组描述">{{
          detail.description || "暂无描述"
        }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{
          detail.enabled ? "正常" : "停用"
        }}</el-descriptions-item>
        <el-descriptions-item label="组长">{{
          detail.leaderName
        }}</el-descriptions-item>
        <el-descriptions-item label="成员">{{
          detail.members.map(m => m.name).join("、")
        }}</el-descriptions-item>
        <el-descriptions-item label="小组任务"
          >共 {{ detail.count }} 项，已完成
          {{ detail.done }} 项</el-descriptions-item
        >
      </el-descriptions>
    </el-dialog>
  </TaskBoard>
</template>
<style scoped lang="scss">
.board-tools {
  padding-top: 2px;
  margin-bottom: 2px;

  .el-input {
    --el-input-height: 36px;
  }

  .el-button:first-of-type {
    width: 82px;
  }

  .el-button:last-child {
    width: 116px;
  }
}
</style>
<style lang="scss">
.maintenance-dialog.el-dialog {
  --field-gap: 14px;

  .el-form-item__label {
    margin-bottom: 10px !important;
    font-weight: 700;
  }
}
</style>
