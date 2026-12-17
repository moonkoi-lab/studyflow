<script setup lang="ts">
import { computed } from "vue";
import { taskStatus, type Task, type TaskAction } from "@/store/taskModel";
import TaskRow from "./TaskRow.vue";
import TaskEmpty from "./TaskEmpty.vue";
const props = defineProps<{
  tasks: Task[];
  selectedId?: string;
  listName: (task: Task) => string;
  today: string;
  canAdd: boolean;
  trash: boolean;
}>();
defineEmits<{
  select: [task: Task];
  toggle: [task: Task];
  command: [task: Task, action: TaskAction];
}>();
const groups = computed(() => {
  if (props.trash) return [{ title: "垃圾桶", items: props.tasks }];
  return [
    {
      title: "进行中",
      items: props.tasks.filter(t => taskStatus(t) === "进行中")
    },
    {
      title: "未开始",
      items: props.tasks.filter(t => taskStatus(t) === "未开始")
    },
    {
      title: "已完成",
      items: props.tasks.filter(t => taskStatus(t) === "已完成")
    }
  ].filter(g => g.items.length);
});
</script>
<template>
  <div class="task-list">
    <TaskEmpty v-if="!tasks.length" :can-add="canAdd" />
    <template v-else>
      <section v-for="group in groups" :key="group.title">
        <h2>{{ group.title }} · {{ group.items.length }}</h2>
        <ul>
          <TaskRow
            v-for="task in group.items"
            :key="task.id"
            :task="task"
            :today="today"
            :list-name="listName(task)"
            :selected="task.id === selectedId"
            @select="$emit('select', task)"
            @toggle="$emit('toggle', task)"
            @command="$emit('command', task, $event)"
          />
        </ul>
      </section>
    </template>
  </div>
</template>
<style scoped lang="scss">
.task-list {
  flex: 1;
  min-height: 0;
  overflow: auto;
  overflow-wrap: anywhere;

  section + section {
    padding-top: 10px;
    margin-top: 10px;
    border-top: 1px solid #eaecf1;
  }

  h2 {
    margin-bottom: 10px;
    font-size: 12px;
    font-weight: 400;
    line-height: 14px;
    color: #9298a5;
  }

  ul {
    display: grid;
    gap: 10px;
  }
}
</style>
