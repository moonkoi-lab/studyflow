import { computed } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { useUserStore } from "./modules/user";
import { useTaskStore } from "./modules/tasks";
import { people } from "@/mocks/groups";
import { registered, demoAccount, registerAccount } from "@/mocks/registration";
import { announcements } from "@/mocks/announcements";
import { getToken } from "@/utils/auth";
import router from "@/router";

export interface ManagedUser {
  username: string;
  name: string;
  role: "ADMIN" | "LEARNER";
  enabled: boolean;
}
export function useAdmin() {
  const user = useUserStore(),
    tasks = useTaskStore();
  const accounts = computed(() =>
    user.canAdmin
      ? people
          .filter(p => demoAccount(p.id) || registered(p.id))
          .map(p => ({
            username: p.id,
            name: user.profiles[p.id]?.name ?? p.name,
            role: p.role,
            enabled: p.enabled,
            joined: p.joined,
            leader: tasks.leadsGroup(p.id)
          }))
      : []
  );
  const recent = computed(() =>
    user.canAdmin
      ? announcements.value
          .filter(a => a.publishedAt)
          .sort((a, b) => Date.parse(b.publishedAt) - Date.parse(a.publishedAt))
      : []
  );
  function allowed() {
    const token = getToken();
    if (
      !user.account?.enabled ||
      !token?.accessToken ||
      token.expires <= Date.now()
    )
      void user.ensureSession().then(ok => {
        if (!ok) router.replace("/login");
      });
    else if (user.canAdmin) return true;
    else router.replace("/access-denied");
    return false;
  }
  async function save(
    input: ManagedUser,
    initial?: { email: string; password: string }
  ) {
    const { username, name, enabled, role } = input;
    if (!allowed()) return false;
    const actor = user.businessId;
    const existing = accounts.value.find(a => a.username === username);
    if (
      !username.trim() ||
      !name.trim() ||
      !["ADMIN", "LEARNER"].includes(role) ||
      typeof enabled !== "boolean" ||
      (!initial && !existing)
    ) {
      ElMessage.warning("请检查用户信息");
      return false;
    }
    const protectedAccount = () =>
      existing?.role === "ADMIN" &&
      existing.enabled &&
      (!enabled || role !== "ADMIN") &&
      (username === actor ||
        accounts.value.filter(a => a.enabled && a.role === "ADMIN").length <=
          1);
    if (protectedAccount()) {
      ElMessage.warning("不能停用或降级当前管理员或最后一位有效管理员");
      return false;
    }
    const changes = [];
    if (role !== (existing?.role ?? "LEARNER"))
      changes.push(role === "ADMIN" ? "授予管理员权限" : "撤销管理员权限");
    if (!enabled && (existing?.enabled ?? true)) changes.push("停用账号");
    if (
      changes.length &&
      !(await ElMessageBox.confirm(
        "确认对 " + username + " 执行以下操作？" + changes.join("、"),
        "确认用户变更",
        { confirmButtonText: "确定", cancelButtonText: "取消" }
      ).catch(() => false))
    )
      return false;
    if (!allowed() || user.businessId !== actor || protectedAccount())
      return false;
    if (initial) {
      if (
        !initial.email.trim() ||
        !(await registerAccount(
          username,
          initial.password,
          () => actor === user.businessId && allowed()
        ))
      ) {
        ElMessage.warning("新增失败，请检查用户名和密码");
        return false;
      }
    }
    const target = people.find(p => p.id === username);
    if (!target) return false;
    target.enabled = enabled;
    target.role = role;
    user.profiles[username] = {
      ...user.profiles[username],
      name: name.trim(),
      ...(initial ? { email: initial.email.trim() } : {})
    };
    ElMessage.success("用户信息已更新");
    return true;
  }
  async function withdraw(id: string) {
    if (!allowed()) return false;
    const actor = user.businessId;
    const item = recent.value.find(a => a.id === id);
    if (item?.status !== "published") return false;
    if (
      !(await ElMessageBox.confirm(
        "下线后学习者将无法查看该公告，确认下线？",
        "下线公告",
        { confirmButtonText: "下线", cancelButtonText: "取消" }
      ).catch(() => false))
    )
      return false;
    if (!allowed() || user.businessId !== actor || item.status !== "published")
      return false;
    item.status = "withdrawn";
    ElMessage.success("公告已下线");
    return true;
  }
  function publish(title: string, body: string) {
    if (!allowed() || !title.trim() || !body.trim()) return false;
    announcements.value.unshift({
      id: crypto.randomUUID(),
      title: title.trim(),
      body: body.trim(),
      publisher: user.profile.name,
      publisherId: user.businessId,
      publishedAt: new Date().toISOString(),
      status: "published"
    });
    ElMessage.success("公告已发布");
    return true;
  }
  function editNotice(id: string, title: string, body: string) {
    if (!allowed()) return false;
    const notice = recent.value.find(a => a.id === id);
    if (!notice || !title.trim() || !body.trim()) {
      ElMessage.warning("公告不存在或内容为空");
      return false;
    }
    Object.assign(notice, {
      title: title.trim(),
      body: body.trim(),
      updatedAt: new Date().toISOString()
    });
    ElMessage.success("公告已保存");
    return true;
  }
  return { accounts, recent, save, allowed, publish, withdraw, editNotice };
}
