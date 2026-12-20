import Cookies from "js-cookie";
import { useUserStoreHook } from "@/store/modules/user";
import { storageLocal, isString, isIncludeAllChildren } from "@pureadmin/utils";

// 清理旧演示登录遗留值，访问令牌只在当前页面内存中使用。
Cookies.remove("authorized-token");
Cookies.remove("multiple-tabs");
storageLocal().removeItem("user-info");
let token: { accessToken: string; expires: number } | undefined;
export const getToken = () => token;
export function setToken(data: { accessToken: string; expires: string }) {
  const expires = Date.parse(data.expires);
  if (!data.accessToken || !(expires > Date.now())) throw new Error("无效会话");
  token = { accessToken: data.accessToken, expires };
}
export function removeToken() {
  token = undefined;
}

/** 格式化token（jwt格式） */
export const formatToken = (token: string): string => {
  return "Bearer " + token;
};

/** 是否有按钮级别的权限（根据登录接口返回的`permissions`字段进行判断）*/
export const hasPerms = (value: string | Array<string>): boolean => {
  if (!value) return false;
  const allPerms = "*:*:*";
  const { permissions } = useUserStoreHook();
  if (!permissions) return false;
  if (permissions.length === 1 && permissions[0] === allPerms) return true;
  const isAuths = isString(value)
    ? permissions.includes(value)
    : isIncludeAllChildren(value, permissions);
  return isAuths ? true : false;
};
