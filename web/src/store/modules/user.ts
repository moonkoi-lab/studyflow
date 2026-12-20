import { defineStore } from "pinia";
import { ElMessage } from "element-plus";
import { isAxiosError } from "axios";
import { store, router, resetRouter, routerArrays } from "../utils";
import {
  getLogin,
  currentUser,
  logoutApi,
  refreshTokenApi,
  type Profile,
  type Session
} from "@/api/user";
import { useMultiTagsStoreHook } from "./multiTags";
import { getToken, setToken, removeToken } from "@/utils/auth";

// 只持久化随机会话标记，跨标签页切换账号时阻止旧请求以新身份重放。
const marker = "studyflow-session";
let generation = localStorage.getItem(marker);
let refreshing: Promise<void> | undefined;
async function serialize<T>(action: () => Promise<T>): Promise<T> {
  return navigator.locks
    ? navigator.locks.request("studyflow-auth", action)
    : action();
}
export const useUserStore = defineStore("pure-user", {
  state: () => ({
    id: "",
    username: "",
    avatar: "",
    nickname: "",
    email: "",
    enabled: false,
    roles: [] as string[],
    permissions: [] as string[],
    profiles: Object.create(null) as Record<
      string,
      { name?: string; avatar?: string; email?: string }
    >
  }),
  getters: {
    businessId: state =>
      import.meta.env.DEV && state.id ? "real:" + state.id : "",
    account: state => (state.id ? { enabled: state.enabled } : null),
    canAdmin: state => state.enabled && state.roles.includes("admin"),
    profile(): { name: string; avatar: string; email: string } {
      const changes = this.profiles[this.businessId];
      return {
        name: changes?.name ?? (this.nickname || this.username),
        avatar: changes?.avatar ?? this.avatar,
        email: changes?.email ?? this.email
      };
    },
    roleLabel: state =>
      state.roles.includes("admin") ? "系统管理员" : "普通学习者"
  },
  actions: {
    updateProfile(
      id: string,
      change: { name: string; email: string } | { avatar: string }
    ) {
      if (!this.enabled || !id || id !== this.businessId) return false;
      this.profiles[id] = { ...this.profiles[id], ...change };
      return true;
    },
    async applyProfile(data: Profile) {
      if (
        !data.id ||
        !data.enabled ||
        !["ADMIN", "LEARNER"].includes(data.role)
      )
        throw new Error("无效账号");
      const role = data.role === "ADMIN" ? "admin" : "common";
      if (import.meta.env.DEV) {
        // 业务模块尚未联调，仅在内存成员目录投影显示信息，不参与认证。
        const { people } = await import("@/mocks/groups");
        const id = "real:" + data.id;
        if (!people.some(p => p.id === id))
          people.push({
            id,
            name: data.nickname || data.username,
            avatar: data.avatar || "",
            role: data.role,
            enabled: true,
            joined: ""
          });
      }
      if (this.roles[0] !== role) {
        this.permissions = [];
        this.roles = [role];
      }
      this.$patch({
        id: data.id,
        username: data.username,
        nickname: data.nickname,
        email: data.email,
        enabled: true,
        avatar: data.avatar || ""
      });
    },
    async accept(data: Session) {
      await this.applyProfile(data);
      setToken(data);
      this.permissions = data.permissions;
    },
    async loginByUsername(input: { username: string; password: string }) {
      return serialize(async () => {
        const result = await getLogin(input);
        await this.accept(result.data);
        generation = crypto.randomUUID();
        localStorage.setItem(marker, generation);
        return { success: true };
      });
    },
    clearSession() {
      if (generation === localStorage.getItem(marker))
        localStorage.removeItem(marker);
      generation = null;
      removeToken();
      this.$patch({
        id: "",
        username: "",
        nickname: "",
        avatar: "",
        email: "",
        enabled: false,
        roles: [],
        permissions: []
      });
      useMultiTagsStoreHook().handleTags("equal", [...routerArrays]);
      resetRouter();
    },
    async logOut() {
      try {
        if (getToken()?.expires <= Date.now() + 5000)
          await this.handRefreshToken();
        const expected = generation;
        await serialize(async () => {
          if (!expected || expected !== localStorage.getItem(marker))
            throw new Error("会话已切换");
          await logoutApi();
        });
        this.clearSession();
        await router.replace("/login");
      } catch (error) {
        if (isAxiosError(error) && error.response?.status === 401) {
          this.clearSession();
          await router.replace("/login");
        } else ElMessage.error("退出请求失败，请重试");
      }
    },
    async handRefreshToken() {
      if (!refreshing) {
        const expected = generation;
        refreshing = serialize(async () => {
          if (
            !expected ||
            expected !== generation ||
            expected !== localStorage.getItem(marker)
          )
            throw new Error("会话已切换");
          const { data } = await refreshTokenApi();
          if (
            expected !== generation ||
            expected !== localStorage.getItem(marker) ||
            (this.id && data.id !== this.id)
          )
            throw new Error("会话已切换");
          await this.accept(data);
        })
          .catch(error => {
            if (
              expected === generation &&
              isAxiosError(error) &&
              error.response?.status === 401
            ) {
              this.clearSession();
              if (router.currentRoute.value.name) void router.replace("/login");
            }
            throw error;
          })
          .finally(() => {
            refreshing = undefined;
          });
      }
      return refreshing;
    },
    async ensureSession() {
      if (!generation) return false;
      try {
        if (!getToken()) await this.handRefreshToken();
        const profile = await currentUser();
        if (!generation || profile.id !== this.id)
          throw new Error("身份不一致");
        await this.applyProfile(profile);
        return true;
      } catch {
        if (generation) {
          this.clearSession();
          ElMessage.error("无法确认登录状态，请重新登录");
        }
        return false;
      }
    }
  }
});
export function useUserStoreHook() {
  return useUserStore(store);
}
window.addEventListener("storage", event => {
  if (event.key === marker && generation !== localStorage.getItem(marker))
    location.reload();
});
