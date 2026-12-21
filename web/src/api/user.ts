import { http } from "@/utils/http";

export interface Profile {
  version: number;
  id: string;
  username: string;
  nickname: string;
  email: string;
  avatar: string | null;
  enabled: boolean;
  role: "ADMIN" | "LEARNER";
}
export interface Session extends Profile {
  accessToken: string;
  expires: string;
  permissions: string[];
  roles: string[];
}
type Result<T> = { success: boolean; data: T; message: string };
const base = "/api/v1";
export async function currentUser() {
  const result = await http.request<Result<Profile>>("get", base + "/me");
  if (!result.success) throw new Error("无法获取用户信息");
  return result.data;
}

// 浏览器负责发送 HttpOnly Cookie。只使用服务端签发的 CSRF 请求头。
export async function csrfHeaders() {
  const csrf = await http.request<
    Result<{ headerName: string; token: string }>
  >("get", base + "/csrf");
  if (!csrf.success || !csrf.data.token) throw new Error("无法获取请求凭据");
  return { [csrf.data.headerName]: csrf.data.token };
}
async function post<T>(path: string, data?: object) {
  const result = await http.request<Result<T>>("post", base + path, {
    data,
    headers: await csrfHeaders()
  });
  if (!result.success) throw new Error("认证请求失败");
  return result;
}
export const registerUser = (input: {
  username: string;
  email: string;
  password: string;
  confirmPassword: string;
}) => post<{ id: string; username: string }>("/register", input);
export const getLogin = (input: { username: string; password: string }) =>
  post<Session>("/login", input);
export const refreshTokenApi = () => post<Session>("/refresh-token");
export const logoutApi = () => post<null>("/logout");
