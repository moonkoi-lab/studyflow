import { ref, watch } from "vue";
import { defineStore } from "pinia";
import { useUserStore } from "./user";
import { api, allPages, reportApi } from "@/api/modules";

export interface Announcement {
  id: string;
  title: string;
  body: string;
  status: "PUBLISHED" | "WITHDRAWN";
  publishedAt: string;
  publisher: string;
  read: boolean;
  version: number;
}
// 仅缓存当前账号的服务端快照。GET 预览不标已读，主动查看才 PUT。
export const useAnnouncementStore = defineStore(
  "studyflow-announcements",
  () => {
    const user = useUserStore(),
      rows = ref<Announcement[]>([]),
      loading = ref(false);
    let epoch = 0;
    watch(
      () => user.id,
      () => {
        epoch++;
        rows.value = [];
        loading.value = false;
      },
      { flush: "sync" }
    );
    async function reload() {
      const current = ++epoch;
      loading.value = true;
      try {
        const data = await allPages<Announcement>("announcements");
        if (epoch === current) rows.value = data;
      } catch (error) {
        if (current === epoch) {
          rows.value = [];
          reportApi(error);
        }
      } finally {
        if (current === epoch) loading.value = false;
      }
    }
    async function markRead(id: string) {
      if (loading.value) return false;
      const current = epoch;
      loading.value = true;
      try {
        const item = await api<Announcement>("announcements/" + id);
        await api("announcements/" + id + "/read", "put");
        const row = rows.value.find(r => r.id === id);
        if (current !== epoch || !row) return false;
        Object.assign(row, item, { read: true });
        return true;
      } catch (error) {
        if (current === epoch) {
          reportApi(error);
          await reload();
        }
        return false;
      } finally {
        if (current === epoch) loading.value = false;
      }
    }
    return { rows, loading, reload, markRead };
  }
);
