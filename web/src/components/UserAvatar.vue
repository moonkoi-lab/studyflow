<script setup lang="ts">
import { ref, watch } from "vue";
import { http } from "@/utils/http";
const props = defineProps<{ src?: string | null }>();
const picture = ref("");
// img 标签不会携带应用的 Bearer，先用已有 Axios 读取，再生成限组件生命周期的地址。
watch(
  () => props.src,
  async (key, _, cleanup) => {
    picture.value = "";
    if (!key || !/^\/api\/v1\/avatars\/[a-f0-9]{32}\.png$/.test(key)) return;
    let active = true;
    let url = "";
    cleanup(() => {
      active = false;
      if (url) URL.revokeObjectURL(url);
    });
    try {
      const blob = await http.request<Blob>("get", key, {
        responseType: "blob"
      });
      if (active) {
        url = URL.createObjectURL(blob);
        picture.value = url;
      }
    } catch {
      /* 文件失效时保留昵称首字 */
    }
  },
  { immediate: true }
);
</script>
<template>
  <el-avatar :key="picture" :src="picture"><slot /></el-avatar>
</template>
