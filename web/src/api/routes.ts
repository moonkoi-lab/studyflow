import { http } from "@/utils/http";

type Result = {
  success: boolean;
  data: Array<any>;
};

export const getAsyncRoutes = () => {
  if (!import.meta.env.DEV)
    return Promise.resolve<Result>({ success: true, data: [] });
  return http.request<Result>("get", "/get-async-routes");
};
