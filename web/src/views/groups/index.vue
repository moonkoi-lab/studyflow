<script setup lang="ts">
import SecondaryMenuFrame from "@/components/SecondaryMenuFrame.vue";
import UserAvatar from "@/components/UserAvatar.vue";
import { computed, ref, watch } from "vue";
import { useRouter, useRoute } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import dayjs from "dayjs";
import Grid from "~icons/lucide/grid-3x3";
import Folder from "~icons/lucide/folder";
import Person from "~icons/lucide/user";
import Checks from "~icons/lucide/list-checks";
import Plus from "~icons/lucide/plus";
import { useTaskStore } from "@/store/modules/tasks";
import { useUserStore } from "@/store/modules/user";
import {
  canToggle,
  progress,
  type Task,
  type TaskAction
} from "@/store/taskModel";
import TaskBoard from "../welcome/TaskBoard.vue";
import TaskFormDialog from "../welcome/TaskFormDialog.vue";
import TaskDetailDialog from "../welcome/TaskDetailDialog.vue";
import TaskActionMenu from "../welcome/TaskActionMenu.vue";
import TaskProgressDialog from "../welcome/TaskProgressDialog.vue";
import GroupDialog from "./GroupDialog.vue";
const store = useTaskStore(),
  user = useUserStore(),
  router = useRouter(),
  route = useRoute();
const mode = ref<"create" | "join" | "add">(),
  assigning = ref(false),
  search = ref(""),
  detail = ref(""),
  feedback = ref("");
const group = computed(() =>
  store.groups.find(g => g.id === route.query.group)
);
const managed = computed(() =>
  group.value
    ? group.value.leader && group.value.enabled
      ? group.value
      : undefined
    : store.groups.find(g => g.leader && g.enabled)
);
const managing = computed(
  () =>
    group.value?.enabled && group.value.leader && route.query.tab === "members"
);
function go(id?: string, members = false) {
  router.push({
    path: "/groups",
    query: { group: id, tab: members ? "members" : undefined }
  });
}
watch(
  [() => route.fullPath, () => user.username, () => group.value?.leader],
  () => {
    mode.value = undefined;
    assigning.value = false;
    detail.value = feedback.value = search.value = "";
    if (
      !store.failed &&
      route.path === "/groups" &&
      ((route.query.group && !group.value) ||
        (route.query.tab === "members" && !managing.value))
    ) {
      ElMessage.warning("无权访问该小组或成员管理");
      router.replace("/access-denied");
    }
  },
  { immediate: true }
);
const all = computed(() => store.filtered("all").filter(t => t.group));
const tasks = computed(() =>
  all.value.filter(t => t.group?.id === group.value?.id)
);
function summary(rows: Task[]) {
  const done = rows.filter(t => progress(t) === 100).length;
  return {
    total: rows.length,
    done,
    rate: rows.length ? Math.round((done * 100) / rows.length) : 0
  };
}
const cards = computed(() => store.groups);
const members = computed(() =>
  group.value?.members
    .filter(m => (m.name + m.username + m.id).includes(search.value.trim()))
    .map(m => ({
      ...m,
      ...summary(tasks.value.filter(t => t.group?.assignee === m.id))
    }))
);
const metrics = computed(() => {
  const { total, done, rate } = summary(tasks.value);
  return [
    ["小组成员", group.value?.members.length, "成员数量"],
    ["小组任务", total, "全部任务"],
    ["已完成", done, "任务数"],
    ["完成率", rate + "%", done + " / " + total]
  ];
});
const selected = computed(() => tasks.value.find(t => t.id === detail.value));
const updating = computed(() => tasks.value.find(t => t.id === feedback.value));
function open(t: Task, action: TaskAction = "view") {
  if (action === "update") feedback.value = t.id;
  else detail.value = t.id;
}
async function toggle(task: Task) {
  if (
    task.steps.some(s => !s.done) &&
    !(await ElMessageBox.confirm(
      "还有未完成子项，确认全部完成？",
      "完成任务"
    ).catch(() => false))
  )
    return;
  store.toggle(task.id);
}
async function remove(id: string, uid: string) {
  if (
    !(await ElMessageBox.confirm(
      "移除后将保留该成员的历史任务及记录。",
      "确认移除成员？",
      { confirmButtonText: "移除" }
    ).catch(() => false))
  )
    return;
  const error = await store.removeMember(id, uid);
  if (error) ElMessage.warning(error);
  else ElMessage.success("已移除成员");
}
async function copy(code: string) {
  try {
    await navigator.clipboard.writeText(code);
    ElMessage.success("邀请码已复制");
  } catch {
    ElMessage.warning("请手动复制邀请码");
  }
}
</script>
<template>
  <div v-loading="store.loading" class="collab">
    <SecondaryMenuFrame
      ><aside>
        <h2>小组协作</h2>
        <p>我的学习小组</p>
        <el-menu
          :key="String(assigning)"
          :default-active="managing ? 'members' : group?.id || 'home'"
        >
          <el-menu-item index="home" @click="go()"
            ><Grid />我的小组</el-menu-item
          >
          <el-menu-item
            v-for="g in store.groups"
            :key="g.id"
            :index="g.id"
            @click="go(g.id)"
            ><Folder /><span>{{ g.name }}</span></el-menu-item
          >
          <template v-if="managed">
            <el-menu-item index="members" @click="go(managed.id, true)"
              ><Person />小组成员</el-menu-item
            >
            <el-menu-item
              index="assign"
              :title="managed.name"
              @click="assigning = true"
              ><Checks />任务分配</el-menu-item
            >
          </template>
        </el-menu>
      </aside></SecondaryMenuFrame
    >
    <el-button v-if="store.failed" @click="store.reload()"
      >加载失败，重试</el-button
    >
    <TaskBoard
      v-else-if="!group"
      title="我的小组"
      subtitle="协作学习，彼此看见进度"
    >
      <div class="board-tools">
        <el-button type="primary" @click="mode = 'create'"
          ><Plus />创建小组</el-button
        ><el-button @click="mode = 'join'">加入小组</el-button>
      </div>
      <div v-if="cards.length" class="cards">
        <article v-for="g in cards" :key="g.id" :title="g.description">
          <Grid />
          <h2>{{ g.name }}</h2>
          <p>{{ g.leader ? "组长" : "成员" }} · {{ g.memberCount }} 名成员</p>
          <el-progress :percentage="g.rate" />
          <el-button @click="go(g.id)">进入小组</el-button>
        </article>
      </div>
      <el-empty v-else description="暂无学习小组" />
    </TaskBoard>
    <TaskBoard
      v-else-if="managing"
      title="小组成员管理"
      :subtitle="group.name + ' · 仅组长可维护'"
    >
      <div class="board-tools">
        <el-input v-model="search" clearable placeholder="搜索成员" /><el-button
          type="primary"
          @click="mode = 'add'"
          ><Plus />添加成员</el-button
        >
      </div>
      <el-table :data="members" row-key="id">
        <el-table-column label="成员" min-width="240"
          ><template #default="{ row }"
            ><UserAvatar :size="28" :src="row.avatar">{{
              row.name[0]
            }}</UserAvatar
            >{{ row.name }}</template
          ></el-table-column
        >
        <el-table-column label="组内身份" min-width="200"
          ><template #default="{ row }">{{
            row.leader ? "组长" : "普通成员"
          }}</template></el-table-column
        >
        <el-table-column label="分配任务" prop="total" min-width="190" />
        <el-table-column label="完成率" min-width="270"
          ><template #default="{ row }"
            ><el-progress :percentage="row.rate" /></template
        ></el-table-column>
        <el-table-column label="操作" min-width="200"
          ><template #default="{ row }"
            ><el-button
              link
              type="primary"
              @click="row.leader ? go(group.id) : remove(group.id, row.id)"
              >{{ row.leader ? "查看" : "移除" }}</el-button
            ></template
          ></el-table-column
        >
      </el-table>
    </TaskBoard>
    <TaskBoard
      v-else
      :title="group.name"
      :subtitle="
        !group.enabled
          ? '已停用 · 仅可查看'
          : '当前身份：' + (group.leader ? '小组组长' : '普通成员')
      "
      :aria-description="group.description"
    >
      <div v-if="group.leader && group.enabled" class="board-tools">
        <el-button type="primary" @click="assigning = true"
          ><Plus />分配任务</el-button
        >
        <el-button @click="go(group.id, true)">成员管理</el-button
        ><span class="code">邀请码：{{ group.code }}</span
        ><el-button @click="copy(group.code!)">复制</el-button>
      </div>
      <div v-else-if="!group.enabled" class="board-tools">
        <el-tag type="warning">停用</el-tag>仅可查看历史任务及评论
      </div>
      <div v-else class="board-tools">
        <el-tag>普通成员</el-tag>仅能更新本人任务及查看组内公开进度
      </div>
      <section class="metrics">
        <article v-for="[label, value, hint] in metrics" :key="label">
          {{ label }}<strong>{{ value }}</strong
          ><small>{{ hint }}</small>
        </article>
      </section>
      <h3>小组任务</h3>
      <el-table
        :data="tasks"
        row-key="id"
        empty-text="暂无小组任务"
        @row-click="open($event)"
      >
        <el-table-column
          label="学习任务"
          prop="title"
          min-width="330"
          show-overflow-tooltip
        />
        <el-table-column label="负责人" min-width="170"
          ><template #default="{ row }">{{
            row.group.assigneeName
          }}</template></el-table-column
        >
        <el-table-column label="截止日期" min-width="170"
          ><template #default="{ row }">{{
            row.due ? dayjs(row.due).format("M月D日") : "未设置"
          }}</template></el-table-column
        >
        <el-table-column label="完成进度" min-width="250"
          ><template #default="{ row }"
            ><el-progress :percentage="progress(row)" /></template
        ></el-table-column>
        <el-table-column label="操作" min-width="180"
          ><template #default="{ row }"
            ><span @click.stop
              ><TaskActionMenu
                :task="row"
                @command="open(row, $event)" /></span></template
        ></el-table-column>
      </el-table>
    </TaskBoard>
    <GroupDialog
      v-if="mode && (mode !== 'add' || managing)"
      :id="group?.id || ''"
      :mode="mode"
      @close="mode = undefined"
    />
    <TaskFormDialog
      v-if="assigning && managed"
      :group-id="managed.id"
      view="all"
      @close="assigning = false"
    />
    <TaskDetailDialog
      v-if="selected"
      :key="selected.id"
      :compact="!canToggle(selected!)"
      :task="selected"
      @close="detail = ''"
      @command="open(selected, $event)"
      @toggle="toggle(selected)"
    />
    <TaskProgressDialog
      v-if="updating"
      feedback
      :task="updating"
      @close="feedback = ''"
    />
  </div>
</template>
<style scoped lang="scss">
.collab {
  --el-color-primary: #2372f7;

  display: flex;
  height: 100%;
  color: #202329;
  background: white;
}

.task-board {
  flex: 1;
  min-width: 0;
}

aside {
  flex: 0 0 236px;
  width: 236px;
  padding: 12px;
  overflow: auto;
  background: #f5f6fb;

  h2 {
    font-size: 17px;
    font-weight: 700;
  }

  p {
    padding-bottom: 6px;
    margin: 4px 0 8px;
    border-bottom: 1px solid #eaecf1;
  }

  .el-menu {
    background: transparent;
    border: none;
  }

  .el-menu-item {
    gap: 10px;
    height: 36px;
    padding: 0 10px !important;
    margin-bottom: 8px;
    color: #202329;
    border-radius: 7px;
  }

  .is-active {
    font-weight: 700;
    background: #e1e7fc;
  }

  svg {
    flex: none;
    width: 18px;
    height: 18px;
  }
}

h2,
aside span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

svg :deep(*) {
  stroke-width: 1.75;
}

p,
.metrics,
.board-tools {
  font-size: 12px;
  color: #858c99;
}

.board-tools .el-input {
  --el-input-height: 36px;

  width: 280px;
}

.board-tools .el-button,
.cards .el-button,
.code,
.el-tag {
  width: 100px;
  height: 36px;
  font-size: 12px;
  font-weight: 700;
  color: #2372f7;
}

.el-tag {
  height: 26px;
  border: 0;
}

.board-tools .el-button--primary {
  width: 116px;
  color: white;
}

.code {
  display: grid;
  place-items: center;
  width: 152px;
  user-select: text;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
}

.code + .el-button {
  width: 76px;
}

.cards,
.metrics {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(350px, 100%), 350px));
  gap: 16px;
}

.cards {
  margin-top: 4px;

  article {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    justify-content: space-between;
    height: 208px;
    padding: 18px 18px 10px;
  }

  svg {
    width: 28px;
    height: 28px;
    color: #2372f7;
  }

  h2 {
    max-width: 100%;
    font-size: 18px;
    font-weight: 700;
  }
}

article {
  background: #f5f6fb;
  border-radius: 8px;
}

.metrics {
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;

  article {
    height: 106px;
    padding: 14px;
  }

  strong {
    display: block;
    margin: 5px 0;
    font-size: 25px;
    line-height: 32px;
    color: #202329;
  }

  small {
    font-size: 11px;
  }
}

h3 {
  font-size: 16px;
  font-weight: 700;
  line-height: 20px;
}

.el-avatar {
  margin-right: 10px;
  vertical-align: middle;
}

:deep(.el-progress__text) {
  font-size: 12px !important;
  color: #2372f7;
}

:deep(.el-progress-bar__inner) {
  background: #2372f7;
}
</style>
