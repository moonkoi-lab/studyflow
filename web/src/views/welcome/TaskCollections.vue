<script setup lang="ts">
import { useMediaQuery } from "@vueuse/core";
const compact = useMediaQuery("(max-width: 1439px)");
import { computed, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessageBox, type FormInstance } from "element-plus";
import dayjs from "dayjs";
import Plus from "~icons/lucide/plus";
import type { CollectionKind, TaskMenuItem } from "@/components/TaskMenu/types";
import { useTaskStore } from "@/store/modules/tasks";
import TaskBoard from "./TaskBoard.vue";
import TaskDialog from "./TaskDialog.vue";
const route = useRoute();
const router = useRouter();
const store = useTaskStore();
const labels = { lists: "清单", tags: "标签" };
const form = ref<FormInstance>();
const draft = ref<{
  kind: CollectionKind;
  name: string;
  id?: string;
  version?: number;
}>();
const error = computed(() =>
  draft.value
    ? store.nameError(draft.value.kind, draft.value.name, draft.value.id)
    : ""
);
function open(kind: CollectionKind, item?: TaskMenuItem) {
  draft.value = {
    kind,
    name: item ? store.collectionName(kind, item.title) : "",
    id: item?.id,
    version: item?.version
  };
}
watch(
  () => route.query.create,
  kind => {
    if (kind === "lists" || kind === "tags") {
      open(kind);
      router.replace({ query: { task: "manage" } });
    }
  },
  { immediate: true }
);
async function submit() {
  if (!(await form.value?.validate().catch(() => false)) || !draft.value)
    return false;
  const { kind, name, id } = draft.value;
  return await store.saveCollection(kind, name, id, draft.value.version);
}
async function remove(kind: CollectionKind, item: TaskMenuItem) {
  const hint =
    kind === "lists"
      ? "关联任务会移入收集箱，已删除的任务仍在垃圾桶。"
      : "只解除标签关联，不会删除任务。";
  const ok = await ElMessageBox.confirm(
    "确定删除「" + store.collectionName(kind, item.title) + "」吗？" + hint,
    "删除" + labels[kind],
    {
      confirmButtonText: "确认删除",
      cancelButtonText: "取消",
      confirmButtonClass: "el-button--danger",
      center: false
    }
  ).catch(() => false);
  if (ok) store.deleteCollection(kind, item.id);
}
</script>
<template>
  <TaskBoard title="标签与学习清单" subtitle="分类整理你的学习任务">
    <div class="board-tools collections-tools">
      <el-button type="primary" @click="open('tags')"
        ><Plus />新建标签</el-button
      >
      <el-button @click="open('lists')"><Plus />新建清单</el-button>
    </div>
    <el-table
      :data="store.collections"
      height="100%"
      row-key="id"
      empty-text="暂无清单和标签"
    >
      <el-table-column label="名称" :min-width="compact ? 200 : 320"
        ><template #default="{ row }"
          ><el-button
            link
            class="name"
            @click="router.push({ query: { task: row.id } })"
            >{{ store.collectionName(row.kind, row.title) }}</el-button
          ></template
        ></el-table-column
      >
      <el-table-column label="类型" :min-width="compact ? 105 : 190"
        ><template #default="{ row }">{{
          row.kind === "lists" ? "学习清单" : "标签"
        }}</template></el-table-column
      >
      <el-table-column
        label="关联任务"
        prop="total"
        :min-width="compact ? 95 : 160"
      />
      <el-table-column label="创建日期" :min-width="compact ? 120 : 220"
        ><template #default="{ row }">{{
          dayjs(row.created).format("M月D日")
        }}</template></el-table-column
      >
      <el-table-column label="操作" :min-width="compact ? 115 : 218"
        ><template #default="{ row }"
          ><div class="actions">
            <el-button link type="primary" @click="open(row.kind, row)"
              >编辑</el-button
            ><el-button link type="primary" @click="remove(row.kind, row)"
              >删除</el-button
            >
          </div></template
        ></el-table-column
      >
    </el-table>
    <TaskDialog
      v-if="draft"
      :title="(draft.id ? '编辑' : '新建') + labels[draft.kind]"
      :confirm-text="draft.id ? '保存' : '创建'"
      :submit="submit"
      @close="draft = undefined"
    >
      <el-form ref="form" :model="draft" label-position="top" @submit.prevent>
        <el-form-item
          prop="name"
          :label="labels[draft.kind] + '名称'"
          :rules="[
            {
              validator: () => (error ? new Error(error) : true),
              trigger: 'blur'
            }
          ]"
          ><el-input v-model="draft.name" placeholder="请输入名称"
        /></el-form-item>
      </el-form>
    </TaskDialog>
  </TaskBoard>
</template>
<style scoped lang="scss">
.task-board .collections-tools {
  gap: 12px;
  height: 42px;

  .el-button {
    width: 116px;
  }
}

.name {
  padding: 0;
  font: inherit;
  color: inherit;
  text-align: left;
  white-space: normal;
}

.actions {
  display: flex;
  align-items: center;

  .el-button {
    padding: 0;
    font-size: 13px;
    font-weight: 400;
  }

  .el-button + .el-button {
    margin-left: 8px;
  }

  .el-button + .el-button::before {
    width: 2px;
    height: 2px;
    margin-right: 8px;
    content: "";
    background: currentcolor;
    border-radius: 50%;
  }
}
</style>
