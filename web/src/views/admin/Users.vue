<script setup lang="ts">
import { computed, reactive, ref, watch } from "vue";
import dayjs from "dayjs";
import Plus from "~icons/lucide/plus";
import { useAdmin, type ManagedUser } from "@/store/admin";
import { useUserStore } from "@/store/modules/user";
import TaskBoard from "../welcome/TaskBoard.vue";
import UserDialog from "./UserDialog.vue";
const user = useUserStore();
const { accounts, save } = useAdmin();
const filter = reactive({ keyword: "", role: "" });
const query = ref({ ...filter }),
  page = ref(1),
  editor = ref<ManagedUser | null>();
function search() {
  query.value = { ...filter };
  page.value = 1;
}
const matches = computed(() =>
  accounts.value.filter(a => {
    const { keyword, role } = query.value;
    return (
      (!role || (role === "LEADER" ? a.leader : a.role === role)) &&
      [a.username, a.name].some(v =>
        v.toLowerCase().includes(keyword.trim().toLowerCase())
      )
    );
  })
);
const size = 5;
const pages = computed(() => Math.ceil(matches.value.length / size));
watch(pages, n => (page.value = Math.max(1, Math.min(page.value, n))));
const rows = computed(() =>
  matches.value.slice((page.value - 1) * size, page.value * size)
);
</script>
<template>
  <TaskBoard title="用户管理" subtitle="维护用户账号、角色和启用状态">
    <el-form class="board-tools" @submit.prevent="search">
      <el-input
        v-model="filter.keyword"
        placeholder="搜索用户名或昵称"
        clearable
      />
      <el-select
        v-model="filter.role"
        placeholder="全部角色"
        aria-label="角色筛选"
        ><el-option label="全部角色" value="" /><el-option
          label="普通学习者"
          value="LEARNER" /><el-option
          label="小组组长"
          value="LEADER" /><el-option label="系统管理员" value="ADMIN"
      /></el-select>
      <el-button type="primary" native-type="submit">查询</el-button
      ><el-button type="primary" @click="editor = null"
        ><Plus />新增用户</el-button
      >
    </el-form>
    <el-table :data="rows" row-key="username" empty-text="暂无符合条件的用户">
      <el-table-column
        prop="username"
        label="用户名"
        min-width="230"
        show-overflow-tooltip
      />
      <el-table-column label="角色" min-width="230"
        ><template #default="{ row }">{{
          row.role === "ADMIN"
            ? "系统管理员"
            : row.leader
              ? "小组组长"
              : "普通学习者"
        }}</template></el-table-column
      >
      <el-table-column label="账号状态" min-width="190"
        ><template #default="{ row }"
          ><el-tag :type="row.enabled ? 'primary' : 'warning'">{{
            row.enabled ? "正常" : "停用"
          }}</el-tag></template
        ></el-table-column
      >
      <el-table-column label="加入日期" min-width="210"
        ><template #default="{ row }">{{
          dayjs(row.joined).format("M月D日")
        }}</template></el-table-column
      >
      <el-table-column label="操作" min-width="248"
        ><template #default="{ row }"
          ><el-button link type="primary" @click="editor = row">编辑</el-button
          ><template v-if="row.username !== user.username"
            ><el-divider direction="vertical" /><el-button
              link
              type="primary"
              @click="save({ ...row, enabled: !row.enabled })"
              >{{ row.enabled ? "停用" : "启用" }}</el-button
            ></template
          ></template
        ></el-table-column
      >
    </el-table>
    <footer>
      共 {{ matches.length }} 条记录　 第 {{ page }} 页 / {{ pages || 1
      }}<el-pagination
        v-model:current-page="page"
        hide-on-single-page
        small
        :total="matches.length"
        :page-size="size"
        layout="prev,pager,next"
      />
    </footer>
    <UserDialog
      v-if="editor !== undefined"
      :account="editor ?? undefined"
      @close="editor = undefined"
    />
  </TaskBoard>
</template>
<style scoped lang="scss">
.board-tools {
  padding-top: 2px;
  margin-bottom: 2px;

  :deep(.el-select__caret) {
    opacity: 0;
  }

  :deep(.el-select:hover .el-select__caret) {
    opacity: 1;
  }

  .el-input {
    --el-input-height: 36px;

    width: 300px;
  }

  .el-select {
    width: 180px;
  }

  :deep(.el-select__wrapper) {
    height: 36px;
  }

  .el-button:first-of-type {
    width: 82px;
  }

  .el-button:last-child {
    width: 116px;

    :deep(svg *) {
      stroke-width: 1.75;
    }
  }
}

footer {
  display: flex;
  gap: 18px;
  align-items: center;
  font-size: 12px;
  color: #858c99;
}
</style>
