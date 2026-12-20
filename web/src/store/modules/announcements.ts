import { computed, ref } from "vue";
import { defineStore } from "pinia";
import { announcements, initialReads } from "@/mocks/announcements";
import { useUserStore } from "./user";

export const useAnnouncementStore = defineStore(
  "studyflow-announcements",
  () => {
    const user = useUserStore();
    const reads = ref(initialReads());
    const available = computed(() => {
      const id = user.businessId;
      if (!id || !user.account?.enabled) return [];
      return announcements.value
        .filter(
          a =>
            a.status === "published" &&
            (!a.recipients || a.recipients.includes(id))
        )
        .sort((a, b) => Date.parse(b.publishedAt) - Date.parse(a.publishedAt));
    });
    const rows = computed(() =>
      available.value.map(a => ({
        ...a,
        read: reads.value.get(user.businessId)?.has(a.id) ?? false
      }))
    );
    function markRead(id: string) {
      if (!available.value.some(a => a.id === id)) return false;
      const uid = user.businessId;
      if (!reads.value.has(uid)) reads.value.set(uid, new Set());
      reads.value.get(uid)!.add(id);
      return true;
    }
    return { reads, rows, markRead };
  }
);
