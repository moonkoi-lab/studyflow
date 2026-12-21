<script setup lang="ts">
import { computed, ref, watch } from "vue";
import { ElMessage } from "element-plus";
import dayjs from "dayjs";
import StudyMenu from "../welcome/StudyMenu.vue";
import TaskBoard from "../welcome/TaskBoard.vue";
import { useAnnouncementStore } from "@/store/modules/announcements";
import { useUserStore } from "@/store/modules/user";
const store = useAnnouncementStore();
const user = useUserStore();
const selected = ref<string>();
// 首条仅预览，主动查看才计入阅读记录。
const detail = computed(() =>
  selected.value ? store.rows.find(a => a.id === selected.value) : store.rows[0]
);
watch(
  () => user.id,
  () => {
    selected.value = undefined;
  },
  { flush: "sync" }
);
function unavailable() {
  selected.value = undefined;
  ElMessage.warning("该公告已失效或无权查看");
}
watch(detail, value => {
  if (selected.value && !value) unavailable();
});
void store.reload();
async function view(id: string) {
  if (await store.markRead(id)) selected.value = id;
  else unavailable();
}
</script>
<template>
  <div class="announcements">
    <StudyMenu />
    <TaskBoard title="系统公告" subtitle="了解平台消息与系统更新">
      <el-table v-loading="store.loading" :data="store.rows" row-key="id">
        <el-table-column
          label="公告标题"
          prop="title"
          min-width="560"
          show-overflow-tooltip
        />
        <el-table-column label="发布时间" min-width="230"
          ><template #default="{ row }">{{
            dayjs(row.publishedAt).format("YYYY-MM-DD")
          }}</template></el-table-column
        >
        <el-table-column label="状态" min-width="160"
          ><template #default="{ row }"
            ><el-tag>{{ row.read ? "已读" : "未读" }}</el-tag></template
          ></el-table-column
        >
        <el-table-column label="操作" min-width="158"
          ><template #default="{ row }"
            ><el-button link type="primary" @click="view(row.id)"
              >查看</el-button
            ></template
          ></el-table-column
        >
        <template #empty><el-empty description="暂无系统公告" /></template>
      </el-table>
      <article v-if="detail" aria-live="polite">
        <h2>{{ detail.title }}</h2>
        <p>
          {{ dayjs(detail.publishedAt).format("YYYY年M月D日") }} ·
          {{ detail.publisher }}
        </p>
        <div>{{ detail.body }}</div>
      </article>
    </TaskBoard>
  </div>
</template>
<style scoped lang="scss">
.announcements {
  display: flex;
  height: 100%;
}

.task-board {
  flex: 1;
  min-width: 0;
}

.task-board .el-table {
  flex: none;
  min-height: 0;
}

.el-tag {
  width: 78px;
  height: 26px;
  font-size: 12px;
  font-weight: 700;
  color: #2372f7;
  background: #eef1ff;
  border: 0;
  border-radius: 4px;
}

.el-button {
  padding: 0;
  font-size: 13px;
}

article {
  flex: none;
  min-height: 160px;
  padding: 18px;
  font-size: 14px;
  line-height: 1.5;
  overflow-wrap: anywhere;
  background: #f5f6fb;
  border-radius: 8px;
}

h2 {
  font-size: 17px;
  font-weight: 700;
  line-height: 21px;
}

p {
  margin: 10px 0;
  font-size: 12px;
  line-height: 14px;
  color: #858c99;
}

article div {
  white-space: pre-wrap;
}
</style>
