import dayjs from "dayjs";
import { people } from "./groups";

// 仅管理后台的模拟目录，不能用于登录。
const mockAccountIds = new Set<string>();
export const registered = (id: string) => mockAccountIds.has(id);
export const demoAccount = (id: string) =>
  ["leader", "admin", "common"].includes(id);
export const taken = (id: string) => people.some(p => p.id === id.trim());
export async function registerAccount(
  id: string,
  password: string,
  stillAllowed: () => boolean = () => true
) {
  if (!import.meta.env.DEV || id.trim().startsWith("real:")) return false;
  if (
    !stillAllowed() ||
    !id.trim() ||
    password.length < 8 ||
    !password.trim() ||
    taken(id)
  )
    return false;
  mockAccountIds.add(id);
  people.push({
    id,
    name: id,
    avatar: "",
    role: "LEARNER",
    enabled: true,
    joined: dayjs().format("YYYY-MM-DD")
  });
  return true;
}
