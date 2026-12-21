<script setup lang="ts">
import { ref, watch } from "vue";
import Calendar from "~icons/lucide/calendar-days";
import Clock from "~icons/lucide/clock";
import { canToggle, dateLabel, type Task } from "@/store/taskModel";
import { useTaskStore } from "@/store/modules/tasks";
import TaskSubtasks from "./TaskSubtasks.vue";
import TaskProgress from "./TaskProgress.vue";
import TaskProgressHistory from "./TaskProgressHistory.vue";
import TaskComments from "./TaskComments.vue";
const props = defineProps<{ task?: Task; compact?: boolean }>();
const store = useTaskStore();
const dev = import.meta.env.DEV;
watch(
  () => props.task,
  t => {
    if (t && !t.group) void store.loadDetail(t.id);
  },
  { immediate: true }
);
const tab = ref("history");
const progressPanel = ref<InstanceType<typeof TaskProgress>>();
defineExpose({ openProgress: () => progressPanel.value?.openProgress() });
</script>
<template>
  <aside
    class="task-detail"
    :class="{ 'detail-placeholder': !task }"
    :data-task-id="task?.id"
    aria-label="任务详情"
  >
    <template v-if="task">
      <template v-if="compact && task.group"
        ><p class="description">
          负责人：{{ store.memberName(task.group.assignee) }} · 截止日期：{{
            task.due ? dateLabel(task.due, store.today) : "未设置"
          }}
          {{ task.time }}
        </p>
        <p class="readonly-note">仅可查看他人的任务进度与评论。</p></template
      ><template v-else
        ><header class="due">
          <Calendar /><span>{{
            task.due ? dateLabel(task.due, store.today) : "未设置截止日期"
          }}</span>
          <template v-if="task.time"><Clock />{{ task.time }}</template>
        </header>
        <hr />
        <h2>{{ task.title }}</h2>

        <p v-if="task.group" class="description">
          负责人：{{ store.memberName(task.group.assignee) }}
          {{
            task.group.frozen
              ? " · 小组已停用，仅可查看"
              : canToggle(task)
                ? ""
                : " · 仅可查看他人的任务进度与评论"
          }}
        </p>
      </template>
      <p v-if="task.categoryId" class="description">
        任务类别：{{
          store.categories.find(c => c.id === task.categoryId)?.title
        }}
      </p>
      <p v-if="task.description" class="description">{{ task.description }}</p>
      <TaskProgress ref="progressPanel" :task="task" />
      <hr />
      <TaskSubtasks
        v-if="task.steps.length || (!task.trashed && !task.group)"
        :task="task"
      />
      <div v-if="task.tags.length" class="tags">
        <el-tag v-for="tag in task.tags" :key="tag">{{
          store.currentItem(tag).title
        }}</el-tag>
      </div>
      <hr
        v-if="
          task.tags.length ||
          task.steps.length ||
          (!task.trashed && !task.group)
        "
      />
      <template v-if="compact"
        ><strong>进度记录</strong
        ><TaskProgressHistory
          :records="task.history"
          :initial-note="task.progressNote" />
        <hr />
        <strong>任务评论</strong><TaskComments :task="task" /></template
      ><el-tabs v-else v-model="tab">
        <el-tab-pane label="进度记录" name="history"
          ><TaskProgressHistory
            :records="task.history"
            :initial-note="task.progressNote"
        /></el-tab-pane>
        <el-tab-pane v-if="dev" label="任务评论" name="comments"
          ><TaskComments :task="task"
        /></el-tab-pane>
      </el-tabs>
    </template>
    <template v-else>
      <strong>请选择学习任务</strong>
      <p>选中左侧任务后，在这里查看详细信息</p>
    </template>
  </aside>
</template>
<style scoped lang="scss">
.readonly-note {
  font-size: 12px;
  color: #2372f7;
}

.task-detail {
  --el-color-primary: #2372f7;

  display: flex;
  flex-direction: column;
  gap: 12px;
  min-width: 0;
  min-height: 0;
  padding: 24px 18px 24px 24px;
  overflow-y: auto;
  scrollbar-gutter: stable;
  overscroll-behavior: contain;
  overflow-wrap: anywhere;
  border-left: 1px solid #eaecf1;

  > * {
    flex-shrink: 0;
    min-width: 0;
  }

  hr {
    height: 1px;
    margin: 0;
    background: #eaecf1;
    border: 0;
  }

  h2 {
    font-size: 23px;
    font-weight: 700;
    line-height: 28px;
  }

  :deep(svg *) {
    stroke-width: 1.75;
  }
}

.due {
  display: flex;
  gap: 9px;
  align-items: center;
  height: 30px;
  font-size: 13px;
  color: #9298a5;

  span {
    color: #2372f7;
  }

  svg {
    width: 17px;
    height: 17px;
  }

  svg:first-child {
    width: 18px;
    height: 18px;
  }
}

.description {
  font-size: 13px;
  line-height: 16px;
  color: #9298a5;
}

.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;

  .el-tag {
    min-width: 76px;
    height: 28px;
    font-size: 12px;
    font-weight: 700;
    color: #2372f7;
    background: #eef1ff;
    border: 0;
    border-radius: 4px;
  }
}

.el-tabs {
  --el-tabs-header-height: 28px;

  :deep(.el-tabs__header) {
    height: 28px;
    margin: 0 0 12px;
  }

  :deep(.el-tabs__nav-wrap::after) {
    bottom: 4px;
    height: 1px;
    background: #eaecf1;
  }

  :deep(.el-tabs__nav-wrap) {
    height: 28px;
    margin: 0;
  }

  :deep(.el-tabs__item) {
    box-sizing: content-box;
    align-items: flex-start;
    width: 56px;
    height: 28px;
    padding: 0 12px 0 4px;
    font-size: 14px;
    font-weight: 400;
    line-height: 18px;
    color: #646c7a;
  }

  :deep(.el-tabs__item + .el-tabs__item) {
    padding-left: 12px;
  }

  :deep(.el-tabs__item.is-active) {
    font-weight: 700;
    color: #2372f7;
  }

  :deep(.el-tabs__active-bar) {
    bottom: 4px;
    height: 2px;
    background: #2372f7;
  }
}

.detail-placeholder {
  gap: 8px;
  align-items: center;
  justify-content: center;
  color: #646c7a;
  text-align: center;

  strong {
    font-size: 16px;
    line-height: 20px;
  }

  p {
    font-size: 13px;
    line-height: 16px;
  }
}
</style>
