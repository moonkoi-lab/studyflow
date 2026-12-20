import { people } from "@/mocks/groups";
import { demoAccount, verify } from "@/mocks/registration";
import { defineStore } from "pinia";
import {
  type userType,
  store,
  router,
  resetRouter,
  routerArrays,
  storageLocal
} from "../utils";
import { type RefreshTokenResult, getLogin, refreshTokenApi } from "@/api/user";
import { useMultiTagsStoreHook } from "./multiTags";
import { type DataInfo, setToken, removeToken, userKey } from "@/utils/auth";

export const useUserStore = defineStore("pure-user", {
  state: (): userType & {
    profiles: Record<
      string,
      { name?: string; avatar?: string; email?: string }
    >;
  } => ({
    profiles: Object.create(null),
    // 头像
    avatar: storageLocal().getItem<DataInfo<number>>(userKey)?.avatar ?? "",
    // 用户名
    username: storageLocal().getItem<DataInfo<number>>(userKey)?.username ?? "",
    // 昵称
    nickname: storageLocal().getItem<DataInfo<number>>(userKey)?.nickname ?? "",
    // 页面级别权限
    roles: storageLocal().getItem<DataInfo<number>>(userKey)?.roles ?? [],
    // 按钮级别权限
    permissions:
      storageLocal().getItem<DataInfo<number>>(userKey)?.permissions ?? [],
    // 是否勾选了登录页的免登录
    isRemembered: false,
    // 登录页的免登录存储几天，默认7天
    loginDay: 7
  }),
  getters: {
    account: state => people.find(p => p.id === state.username),
    canAdmin(): boolean {
      return (
        !!this.account?.enabled &&
        this.account.role === "ADMIN" &&
        this.roles.includes("admin")
      );
    },
    profile(state) {
      const changes = state.profiles[state.username];
      return {
        name: changes?.name ?? (state.nickname || state.username),
        avatar: changes?.avatar ?? state.avatar,
        email: changes?.email ?? ""
      };
    },
    roleLabel: state =>
      state.roles.includes("admin")
        ? "系统管理员"
        : state.roles.includes("mock-group-leader")
          ? "小组组长"
          : "普通学习者"
  },
  actions: {
    updateProfile(
      id: string,
      change: { name: string; email: string } | { avatar: string }
    ) {
      if (!this.account?.enabled || !id || id !== this.username) return false;
      this.profiles[id] = { ...this.profiles[id], ...change };
      return true;
    },
    /** 存储头像 */
    SET_AVATAR(avatar: string) {
      this.avatar = avatar;
    },
    /** 存储用户名 */
    SET_USERNAME(username: string) {
      this.username = username;
    },
    /** 存储昵称 */
    SET_NICKNAME(nickname: string) {
      this.nickname = nickname;
    },
    /** 存储角色 */
    SET_ROLES(roles: Array<string>) {
      this.roles = roles;
    },
    /** 存储按钮级别权限 */
    SET_PERMS(permissions: Array<string>) {
      this.permissions = permissions;
    },
    /** 存储是否勾选了登录页的免登录 */
    SET_ISREMEMBERED(bool: boolean) {
      this.isRemembered = bool;
    },
    /** 设置登录页的免登录存储几天 */
    SET_LOGINDAY(value: number) {
      this.loginDay = Number(value);
    },
    /** 登入 */
    async loginByUsername(data: { username: string; password: string }) {
      const id = data.username;
      const account = people.find(p => p.id === id);
      if (!account?.enabled) return { success: false };
      const demo = demoAccount(id);
      if (!demo && !(await verify(id, data.password)))
        return { success: false };
      const result = await getLogin(demo ? data : { username: id });
      if (result.success) {
        if (!account.enabled) return { success: false };
        Object.assign(result.data, {
          username: id,
          nickname: this.profiles[id]?.name ?? account.name,
          avatar: account.avatar,
          roles:
            account.role === "ADMIN"
              ? ["admin"]
              : id === "leader"
                ? ["common", "mock-group-leader"]
                : ["common"],
          permissions:
            account.role === "ADMIN"
              ? ["*:*:*"]
              : ["permission:btn:add", "permission:btn:edit"]
        });
        setToken(result.data);
      }
      return result;
    },
    /** 前端登出（不调用接口） */
    logOut() {
      this.username = "";
      this.avatar = "";
      this.nickname = "";
      this.roles = [];
      this.permissions = [];
      removeToken();
      useMultiTagsStoreHook().handleTags("equal", [...routerArrays]);
      resetRouter();
      router.push("/login");
    },
    /** 刷新`token` */
    async handRefreshToken(data) {
      return new Promise<RefreshTokenResult>((resolve, reject) => {
        refreshTokenApi(data)
          .then(data => {
            if (data) {
              setToken(data.data);
              resolve(data);
            }
          })
          .catch(error => {
            reject(error);
          });
      });
    }
  }
});

export function useUserStoreHook() {
  return useUserStore(store);
}
