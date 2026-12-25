<script setup lang="ts">
import UserAvatar from "@/components/UserAvatar.vue";
import { computed, ref } from "vue";
import { ElMessage } from "element-plus";
import { activityTime, canToggle, type Task } from "@/store/taskModel";
import { useTaskStore } from "@/store/modules/tasks";
const props = defineProps<{ task: Task }>();
const store = useTaskStore();
const comments = computed(() => props.task.comments);
const draft = ref("");
async function send() {
  if (!draft.value.trim()) return ElMessage.warning("请输入评论内容");
  if (!(await store.comment(props.task.id, draft.value))) return;
  draft.value = "";
}
function onEnter(event: KeyboardEvent) {
  if (!event.isComposing && !event.repeat) send();
}
</script>
<template>
  <section class="comments">
    <p v-if="!task.comments.length" class="empty">暂无评论</p>
    <article v-for="(comment, i) in comments" :key="i">
      <UserAvatar :size="30" :src="comment.avatar" :alt="comment.name">{{
        comment.name.slice(0, 1)
      }}</UserAvatar>
      <div>
        <div class="comments-use-data">
          <p>{{ comment.name }} · {{ activityTime(comment.at) }}</p>
          <p>{{ comment.content }}</p>
        </div>
      </div>
    </article>
    <div v-if="canToggle(task)" class="composer">
      <el-input
        v-model="draft"
        aria-label="任务评论"
        placeholder="写下学习心得或评论…"
        @keydown.enter="onEnter"
      />
      <el-button type="primary" @click="send">发送</el-button>
    </div>
  </section>
</template>
<style scoped lang="scss">
.comments {
  display: grid;
  gap: 12px;

  .comments-use-data {
    margin-top: 10px;
  }
}

article {
  display: flex;
  gap: 10px;
  align-items: center;
  min-height: 58px;

  .el-avatar {
    flex: none;
  }

  > div {
    align-self: flex-start;
    min-width: 0;
    font-size: 12px;
    line-height: 15px;
    color: #646c7a;
  }

  p + p {
    margin-top: 4px;
    font-size: 13px;
    line-height: 18px;
    color: #20232a;
  }
}

.empty {
  font-size: 12px;
  color: #9298a5;
}

.composer {
  display: flex;
  gap: 8px;

  .el-input {
    --el-input-placeholder-color: #7c879a;

    height: 36px;
  }

  .el-button {
    flex: 0 0 80px;
    height: 36px;
    font-size: 12px;
    font-weight: 700;
  }
}
</style>
