import { http } from "@/utils/http";
import { csrfHeaders } from "./user";
import { isAxiosError } from "axios";
import { ElMessage } from "element-plus";

export function reportApi(error: unknown) {
  ElMessage.error(
    (isAxiosError(error) && error.response?.data?.message) || "请求失败，请重试"
  );
}
export async function api<T>(
  path: string,
  method: "get" | "post" | "put" | "patch" = "get",
  data?: object,
  version?: number
) {
  const session = localStorage.getItem("studyflow-session");
  const headers: Record<string, string> =
    method === "get" ? {} : await csrfHeaders();
  if (version !== undefined) headers["If-Match"] = '"' + version + '"';
  if (data instanceof FormData) headers["Content-Type"] = "multipart/form-data";
  if (!session || session !== localStorage.getItem("studyflow-session"))
    throw Error("登录已切换");
  const result = await http.request<{ success: boolean; data: T }>(
    method,
    "/api/v1/" + path,
    { headers, ...(method === "get" ? { params: data } : { data }) }
  );
  if (!result.success || session !== localStorage.getItem("studyflow-session"))
    throw Error("请求未完成");
  return result.data;
}

import { ref, shallowRef, watch } from "vue";
interface Page<T> {
  items: T[];
  total: number;
}
// 页码和查询条件共同决定结果，快速翻页时只接收最后一次响应。
export function usePage<T>(path: () => string, params: () => object, size = 5) {
  const page = ref(1),
    total = ref(0),
    rows = shallowRef<T[]>([]),
    loading = ref(false);
  let seq = 0;
  async function reload() {
    const request = ++seq;
    loading.value = true;
    try {
      const data = await api<Page<T>>(path(), "get", {
        ...params(),
        page: page.value,
        size
      });
      if (request !== seq) return;
      total.value = data.total;
      rows.value = data.items;
      if (page.value > 1 && !data.items.length)
        page.value = Math.max(1, Math.ceil(data.total / size));
    } catch (e) {
      if (request === seq) {
        rows.value = [];
        total.value = 0;
        reportApi(e);
      }
    } finally {
      if (request === seq) loading.value = false;
    }
  }
  watch([path, params, page], reload, { immediate: true });
  return { page, total, rows, reload, loading };
}
export async function allPages<T>(path: string) {
  const rows: T[] = [];
  for (let page = 1; ; page++) {
    const result = await api<Page<T>>(path, "get", { page, size: 100 });
    rows.push(...result.items);
    if (!result.items.length || rows.length >= result.total) return rows;
  }
}
