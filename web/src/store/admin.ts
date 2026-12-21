import { ElMessage, ElMessageBox } from "element-plus";
import { api, reportApi } from "@/api/modules";
import { useUserStore } from "./modules/user";
import { currentUser } from "@/api/user";

export interface ManagedUser {
  id?: string;
  version?: number;
  username: string;
  name: string;
  role: "ADMIN" | "LEARNER";
  enabled: boolean;
}
export interface Account extends Required<Omit<ManagedUser, "name">> {
  nickname: string;
  isLeader: boolean;
  createdAt: string;
}
export interface MaintenanceDraft {
  id: string;
  name: string;
  description: string;
  leader: string;
  enabled: boolean;
  version?: number;
}
export interface MaintenanceRow extends MaintenanceDraft {
  leaderId: string;
  leaderName: string;
  members: { id: string; name: string }[];
  count: number;
  done: number;
}

export async function saveUser(
  input: ManagedUser,
  original?: ManagedUser,
  initial?: { email: string; password: string }
) {
  const user = useUserStore();
  const actor = user.id;
  if (!user.canAdmin) return false;
  const { username, name, role, enabled } = input;
  const changes = [];
  if (role !== (original?.role ?? "LEARNER"))
    changes.push(role === "ADMIN" ? "授予管理员权限" : "撤销管理员权限");
  if (!enabled && (original?.enabled ?? true)) changes.push("停用账号");
  if (
    changes.length &&
    !(await ElMessageBox.confirm(
      "确认对 " + username + " 执行以下操作？" + changes.join("、"),
      "确认用户变更",
      { confirmButtonText: "确定", cancelButtonText: "取消" }
    ).catch(() => false))
  )
    return false;
  if (actor !== user.id || !user.canAdmin) return false;
  try {
    await api(
      "admin/users" + (original ? "/" + original.id : ""),
      original ? "patch" : "post",
      {
        nickname: name.trim(),
        role,
        enabled,
        ...(initial ? { username, ...initial } : {})
      },
      original?.version
    );
    if (original?.id === actor) await user.applyProfile(await currentUser());
    ElMessage.success("用户信息已更新");
    return true;
  } catch (error) {
    reportApi(error);
    return false;
  }
}
