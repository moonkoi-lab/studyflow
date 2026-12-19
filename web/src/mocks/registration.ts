import dayjs from "dayjs";
import { people } from "./groups";

// 仅当前运行期保留验证材料，复用已有成员目录。
const credentials = new Map<
  string,
  { salt: Uint8Array<ArrayBuffer>; proof: string }
>();
export const registered = (id: string) => credentials.has(id);
export const demoAccount = (id: string) =>
  ["leader", "admin", "common"].includes(id);
export const taken = (id: string) => people.some(p => p.id === id.trim());
async function proof(password: string, salt: Uint8Array<ArrayBuffer>) {
  const key = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(password),
    "PBKDF2",
    false,
    ["deriveBits"]
  );
  const bits = await crypto.subtle.deriveBits(
    { name: "PBKDF2", hash: "SHA-256", salt, iterations: 600000 },
    key,
    256
  );
  return Array.from(new Uint8Array(bits)).join(".");
}
export async function registerAccount(
  id: string,
  password: string,
  stillAllowed: () => boolean = () => true
) {
  const salt = crypto.getRandomValues(new Uint8Array(16));
  const value = await proof(password, salt);
  if (
    !stillAllowed() ||
    !id.trim() ||
    password.length < 8 ||
    !password.trim() ||
    taken(id)
  )
    return false;
  credentials.set(id, { salt, proof: value });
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
export async function verify(id: string, password: string) {
  const record = credentials.get(id);
  return !!record && record.proof === (await proof(password, record.salt));
}
