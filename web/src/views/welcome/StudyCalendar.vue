<script setup lang="ts">
import { computed, ref, watch } from "vue";
import dayjs from "dayjs";
import Left from "~icons/lucide/chevron-left";
import Right from "~icons/lucide/chevron-right";
import TaskCheckbox from "./TaskCheckbox.vue";
import Plus from "~icons/lucide/plus";
import Calendar from "~icons/lucide/calendar-days";
import Bell from "~icons/lucide/bell";
import Settings from "~icons/lucide/settings";
import Chart from "~icons/lucide/presentation";
import TaskBoard from "./TaskBoard.vue";
import { byDeadline, canToggle, progress, type Task } from "@/store/taskModel";
import { useTaskStore } from "@/store/modules/tasks";
const props = defineProps<{ tasks: Task[] }>();
defineEmits<{
  select: [task: Task];
  toggle: [task: Task];
  create: [date: string];
}>();
const store = useTaskStore();
const links = [
  { path: "/statistics", text: "学习统计", icon: Chart },
  { path: "/calendar", text: "学习日历", icon: Calendar },
  { path: "/announcements", text: "系统公告", icon: Bell },
  { path: "/settings", text: "个人设置", icon: Settings }
];
const selected = ref(store.today);
watch(
  () => store.today,
  (today, old) => {
    if (selected.value === old) selected.value = today;
  }
);
const month = computed(() => dayjs(selected.value).startOf("month"));
function move(offset: number) {
  selected.value = month.value.add(offset, "month").format("YYYY-MM-DD");
}
const dates = computed(() => {
  const offset = (month.value.day() + 6) % 7;
  const length = Math.ceil((offset + month.value.daysInMonth()) / 7) * 7;
  return Array.from({ length }, (_, i) => {
    const date = month.value.add(i - offset, "day");
    return {
      key: date.format("YYYY-MM-DD"),
      number: date.date(),
      outside: !date.isSame(month.value, "month")
    };
  });
});
const grouped = computed(() => {
  const groups = new Map<string, Task[]>();
  for (const task of props.tasks) {
    if (!task.due) continue;
    const items = groups.get(task.due) ?? [];
    items.push(task);
    groups.set(task.due, items);
  }
  for (const items of groups.values()) items.sort(byDeadline);
  return groups;
});
const days = computed(() =>
  dates.value.map(date => ({
    ...date,
    items: grouped.value.get(date.key) ?? []
  }))
);
const daily = computed(() => grouped.value.get(selected.value) ?? []);
const pending = computed(
  () => daily.value.filter(task => progress(task) < 100).length
);
</script>
<template>
  <div class="calendar-page">
    <aside v-show="!store.collapsed">
      <h2>学序</h2>
      <p>学习空间</p>
      <el-menu router default-active="/calendar"
        ><el-menu-item v-for="link in links" :key="link.path" :index="link.path"
          ><component :is="link.icon" />{{ link.text }}</el-menu-item
        ></el-menu
      >
    </aside>
    <TaskBoard title="学习日历" :subtitle="month.format('YYYY 年 M 月')">
      <template #tools
        ><div class="months">
          <el-button aria-label="上个月" @click="move(-1)"><Left /></el-button
          ><el-button @click="selected = store.today">今天</el-button
          ><el-button aria-label="下个月" @click="move(1)"
            ><Right
          /></el-button></div
      ></template>
      <div class="weeks">
        <span v-for="d in '一二三四五六日'" :key="d">周{{ d }}</span>
      </div>
      <div class="days">
        <section
          v-for="day in days"
          :key="day.key"
          :data-day="day.key"
          :class="{
            outside: day.outside,
            today: day.key === store.today,
            selected: day.key === selected
          }"
          @click="selected = day.key"
        >
          <div class="date">
            <el-button
              link
              :aria-label="day.key"
              :aria-pressed="day.key === selected"
              :aria-current="day.key === store.today ? 'date' : undefined"
              @click.stop="selected = day.key"
              >{{ day.number }}</el-button
            >
            <el-button
              v-if="day.items.length > 2"
              link
              class="more"
              @click.stop="selected = day.key"
              >还有 {{ day.items.length - 2 }} 项</el-button
            >
          </div>
          <el-button
            v-for="task in day.items.slice(0, 2)"
            :key="task.id"
            link
            class="entry"
            :class="{ done: progress(task) === 100 }"
            :title="task.title"
            @click.stop="
              selected = day.key;
              $emit('select', task);
            "
            >{{ task.title }}</el-button
          >
        </section>
      </div>
      <section class="daily">
        <header>
          <h2>{{ dayjs(selected).format("M 月 D 日") }} · 学习任务</h2>
          <span>{{ pending }} 项待完成</span
          ><el-button type="primary" @click="$emit('create', selected)"
            ><Plus />新建任务</el-button
          >
        </header>
        <p v-if="!daily.length">当天没有学习任务</p>
        <div v-for="task in daily" :key="task.id" class="daily-row">
          <TaskCheckbox
            :label="'切换完成状态 ' + task.title"
            :checked="progress(task) === 100"
            :disabled="!canToggle(task)"
            @toggle="$emit('toggle', task)"
          />
          <el-button link :title="task.title" @click="$emit('select', task)">{{
            task.title
          }}</el-button
          ><span>{{ progress(task) === 100 ? "已完成" : "待完成" }}</span>
        </div>
      </section>
    </TaskBoard>
  </div>
</template>
<style scoped lang="scss">
.calendar-page {
  display: flex;
  height: 100%;
  font-family: "Noto Sans SC", "PingFang SC", sans-serif;
  color: #202329;
}

aside {
  flex: none;
  width: 236px;
  padding: 12px;
  background: #f5f6fb;

  h2 {
    font-size: 17px;
    font-weight: 700;
    line-height: 20px;
  }

  p {
    padding: 8px 0;
    font-size: 12px;
    line-height: 14px;
    color: #858c99;
    border-bottom: 1px solid #eaecf1;
  }

  .el-menu {
    display: grid;
    gap: 8px;
    margin-top: 8px;
    background: transparent;
    border: 0;
  }

  .el-menu-item {
    gap: 10px;
    height: 36px;
    padding: 0 10px !important;
    color: #202329;
    border-radius: 7px;
  }

  .is-active {
    font-weight: 700;
    background: #e1e7fc;
  }

  svg {
    width: 17px;
    height: 17px;
  }
}

svg :deep(*) {
  stroke-width: 1.75;
}

.calendar-page .task-board {
  flex: 1;
  gap: 12px;
  min-width: 0;

  > :deep(header > span) {
    font-size: 16px;
    font-weight: 700;
  }
}

.months {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.task-board .months .el-button {
  width: 36px;
  height: 36px;
  padding: 0;
  margin: 0;
  border-radius: 6px;

  &:nth-child(2) {
    width: 60px;
    font-size: 12px;
    font-weight: 700;
    color: #2372f7;
  }
}

.weeks,
.days {
  display: grid;
  flex: none;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 8px;
  min-width: 630px;
}

.weeks {
  font-size: 12px;
  line-height: 28px;
  color: #606773;
  text-align: center;
}

.days {
  margin-top: -4px;

  section {
    display: flex;
    flex-direction: column;
    gap: 4px;
    height: 96px;
    padding: 8px;
    cursor: pointer;
    border-radius: 8px;
    box-shadow: inset 0 0 0 1px #eaecf1;
  }

  .outside {
    color: #a0a5ad;
  }

  .selected {
    background: #f0f5ff;
    box-shadow: inset 0 0 0 1.5px #2372f7;
  }

  .today .date,
  .selected .date {
    font-weight: 700;
    color: #2372f7;
  }
}

.date {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 22px;
  font-size: 16px;

  .el-button {
    padding: 0;
    margin: 0;
    font: inherit;
    color: inherit;
  }

  .more {
    font-size: 11px;
    color: #2372f7;
  }
}

.entry.el-button,
.daily-row .el-button {
  justify-content: start;
  min-width: 0;
  padding: 0;
  margin: 0;
  color: #202329;

  :deep(span) {
    display: block;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.entry.el-button {
  width: 100%;
  height: 22px;
  padding: 0 6px;
  font-size: 12px;
  color: #2372f7;
  background: #e6eefd;
  border-radius: 5px;

  &.done {
    color: #15803d;
    background: #e4f3e8;
  }
}

.daily {
  display: grid;
  gap: 7px;
  padding-top: 7px;
  font-size: 12px;
  color: #858c99;
  border-top: 1px solid #eaecf1;

  header,
  .daily-row {
    display: flex;
    gap: 10px;
    align-items: center;
  }

  h2 {
    font-size: 16px;
    font-weight: 700;
    color: #202329;
  }

  header .el-button {
    width: 104px;
    height: 36px;
    margin-left: auto;
    font-size: 12px;
    font-weight: 700;
  }

  svg {
    width: 16px;
    height: 16px;
    margin-right: 3px;
  }

  .daily-row {
    height: 28px;
    padding: 0 4px;

    .el-button {
      font-weight: 400;
    }

    > span:last-child {
      flex: none;
      margin-left: auto;
    }
  }
}
</style>
