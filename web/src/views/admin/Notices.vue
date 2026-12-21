<script setup lang="ts">
import { ref } from "vue";
import dayjs from "dayjs";
import Plus from "~icons/lucide/plus";
import TaskBoard from "../welcome/TaskBoard.vue";
import { api, reportApi, usePage } from "@/api/modules";
import { ElMessage, ElMessageBox } from "element-plus";
import type { Announcement } from "@/store/modules/announcements";
import NoticeDialog from "./NoticeDialog.vue";

const keyword = ref(""),
  query = ref("");
const editor = ref<Announcement | null>();
const size = 5;
function search() {
  query.value = keyword.value.trim().toLowerCase();
  page.value = 1;
}
const { rows, total, page, loading, reload } = usePage<Announcement>(
  () => "admin/announcements",
  () => ({ keyword: query.value }),
  size
);
function published() {
  if (!editor.value) {
    keyword.value = "";
    search();
  }
  void reload();
}
async function withdraw(row: Announcement) {
  if (
    !(await ElMessageBox.confirm(
      "下线后学习者将无法查看该公告，确认下线？",
      "下线公告",
      { confirmButtonText: "下线", cancelButtonText: "取消" }
    ).catch(() => false))
  )
    return;
  try {
    await api(
      "admin/announcements/" + row.id + "/withdraw",
      "post",
      undefined,
      row.version
    );
    ElMessage.success("公告已下线");
  } catch (e) {
    reportApi(e);
  }
  await reload();
}
</script>
<template>
  <TaskBoard title="系统公告" subtitle="发布、编辑、下线公告">
    <el-form class="board-tools" @submit.prevent="search">
      <el-input
        v-model="keyword"
        placeholder="搜索公告标题"
        clearable
        @clear="search"
      />
      <el-button type="primary" native-type="submit">查询</el-button>
      <el-button type="primary" @click="editor = null"
        ><Plus />发布公告</el-button
      >
    </el-form>
    <el-table
      v-loading="loading"
      row-key="id"
      :data="rows"
      :empty-text="query ? '暂无符合条件的公告' : '暂无系统公告'"
    >
      <el-table-column
        label="公告标题"
        prop="title"
        min-width="340"
        show-overflow-tooltip
      />
      <el-table-column label="发布时间" min-width="210"
        ><template #default="{ row }">{{
          dayjs(row.publishedAt).format("M月D日")
        }}</template></el-table-column
      >
      <el-table-column
        label="发布者"
        prop="publisher"
        min-width="180"
        show-overflow-tooltip
      />
      <el-table-column label="发布状态" min-width="170"
        ><template #default="{ row }"
          ><el-tag :type="row.status === 'PUBLISHED' ? 'primary' : 'warning'">{{
            row.status === "published" ? "已发布" : "已下线"
          }}</el-tag></template
        ></el-table-column
      >
      <el-table-column label="操作" min-width="208"
        ><template #default="{ row }">
          <el-button
            link
            type="primary"
            :disabled="row.status !== 'PUBLISHED'"
            @click="editor = row"
            >编辑</el-button
          >
          <template v-if="row.status === 'PUBLISHED'"
            ><el-divider direction="vertical" /><el-button
              link
              type="primary"
              @click="withdraw(row)"
              >下线</el-button
            ></template
          >
        </template></el-table-column
      >
    </el-table>
    <el-pagination
      v-model:current-page="page"
      small
      hide-on-single-page
      :total="total"
      :page-size="size"
      layout="total,prev,pager,next"
    />
    <NoticeDialog
      v-if="editor !== undefined"
      :notice="editor ?? undefined"
      @close="editor = undefined"
      @published="published"
    />
  </TaskBoard>
</template>
<style scoped lang="scss">
.board-tools {
  padding-top: 2px;
  margin-bottom: 2px;

  .el-input {
    --el-input-height: 36px;

    width: 320px;
  }

  .el-button:first-of-type {
    width: 82px;
  }

  .el-button:last-child {
    width: 116px;
  }
}
</style>
