<script setup lang="ts">
import { computed, ref } from "vue";
import Plus from "~icons/lucide/plus";
import { emptyFilter, type TaskFilterValues } from "@/store/taskModel";
import { useTaskStore } from "@/store/modules/tasks";
const props = defineProps<{
  search: boolean;
  inbox: boolean;
  assigned?: boolean;
}>();
const emit = defineEmits<{ create: [] }>();
const filter = defineModel<TaskFilterValues>({ required: true });
const store = useTaskStore();
const expanded = ref(props.search);
const applied = computed(
  () =>
    !!(
      filter.value.categoryId ||
      filter.value.listId ||
      filter.value.status ||
      filter.value.tagId ||
      filter.value.range?.length
    )
);
async function quick(event?: KeyboardEvent) {
  if (
    !props.inbox ||
    event?.isComposing ||
    event?.repeat ||
    !filter.value.keyword.trim()
  )
    return;
  const title = filter.value.keyword;
  if ((await store.add(title, "inbox")) && filter.value.keyword === title)
    filter.value = emptyFilter();
}
</script>
<template>
  <div class="board-tools">
    <el-input
      v-model="filter.keyword"
      clearable
      placeholder="搜索学习任务"
      :title="inbox ? '按 Enter 快捷添加至收集箱' : '搜索学习任务'"
      @keydown.enter="quick"
      ><template v-if="inbox && filter.keyword.trim()" #suffix
        ><el-button link type="primary" @click="quick()"
          >Enter 快捷新增</el-button
        ></template
      ></el-input
    >
    <el-button v-if="!assigned" type="primary" @click="emit('create')"
      ><Plus />新建任务</el-button
    >
    <el-button :aria-expanded="expanded" @click="expanded = !expanded">{{
      !expanded && applied ? "已筛选" : "筛选"
    }}</el-button>
  </div>
  <div v-show="expanded" class="criteria">
    <el-select
      v-model="filter.categoryId"
      placeholder="类别：全部"
      aria-label="类别"
      clearable
      ><template v-if="filter.categoryId" #prefix>类别：</template
      ><el-option
        v-for="i in store.categories"
        :key="i.id"
        :label="i.title"
        :value="i.id"
    /></el-select>
    <el-select
      v-if="!assigned"
      v-model="filter.listId"
      placeholder="清单：全部"
      aria-label="清单"
      clearable
      ><template v-if="filter.listId" #prefix>清单：</template
      ><el-option label="收集箱" value="inbox" /><el-option
        v-for="i in store.lists"
        :key="i.id"
        :label="i.title"
        :value="i.id"
    /></el-select>
    <el-select
      v-model="filter.status"
      placeholder="状态：全部"
      aria-label="状态"
      clearable
      ><template v-if="filter.status" #prefix>状态：</template
      ><el-option
        v-for="s in ['未开始', '进行中', '已完成']"
        :key="s"
        :value="s"
    /></el-select>
    <el-date-picker
      v-model="filter.range"
      type="daterange"
      value-format="YYYY-MM-DD"
      format="YY/MM/DD"
      start-placeholder="日期范围"
      end-placeholder="全部"
      range-separator="至"
      :editable="false"
    />
    <el-select
      v-if="!assigned"
      v-model="filter.tagId"
      placeholder="标签：全部"
      aria-label="标签"
      clearable
      ><template v-if="filter.tagId" #prefix>标签：</template
      ><el-option
        v-for="i in store.tags"
        :key="i.id"
        :value="i.id"
        :label="store.tagName(i.title)"
    /></el-select>
    <el-button @click="filter = emptyFilter()">重置</el-button>
  </div>
</template>
<style scoped lang="scss">
.board-tools .el-input {
  width: 330px;
  height: 36px;
}

.criteria {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  padding: 5px 8px;
  background: #f5f6fb;
  border-radius: 4px;

  .el-select {
    width: 180px;
  }

  .el-select:nth-child(5) {
    width: 130px;
  }

  :deep(.el-select__wrapper) {
    gap: 0;
    min-height: 36px;
    color: #7c879a;
  }

  :deep(.el-select__prefix),
  :deep(.el-select__placeholder) {
    color: #7c879a;
  }

  :deep(.el-select:not(:hover, :focus-within) .el-select__suffix) {
    visibility: hidden;
  }

  :deep(.el-date-editor) {
    flex: none;
    width: 200px;
    height: 36px;
    padding: 0 6px;
  }

  .el-button {
    width: 76px;
    height: 36px;
    font-size: 12px;
    font-weight: 700;
    color: #2372f7;
  }
}
</style>
