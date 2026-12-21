import { http } from "@/utils/http";
import { getToken } from "@/utils/auth";
import { csrfHeaders } from "./user";
import type {
  Task,
  TaskDraft,
  ProgressRecord,
  TaskFilterValues
} from "@/store/taskModel";
import type { TaskMenuItem, CollectionKind } from "@/components/TaskMenu/types";

type Result<T> = { success: boolean; data: T; message: string };
type Page<T> = { items: T[]; total: number };
interface Label {
  total: number;
  id: string;
  name: string;
  color?: string;
  version: number;
  createdAt: string;
}
interface Step {
  id: string;
  title: string;
  done: boolean;
}
interface Row {
  groupId: string | null;
  groupName: string | null;
  assigneeName: string | null;
  assigneeId: string;
  allowedActions: string[];
  id: string;
  version: number;
  title: string;
  description: string | null;
  listId: string | null;
  categoryId: string | null;
  dueDate: string | null;
  dueTime: string | null;
  completedAt: string | null;
  deletedAt: string | null;
  progress: number;
  progressNote: string | null;
  tags: string[];
  steps: Step[];
}
interface Change {
  createdAt: string;
  fromProgress: number;
  toProgress: number;
  note: string | null;
}
export interface Category {
  id: string;
  name: string;
  enabled: boolean;
}

async function read<T>(path: string, params?: object) {
  const result = await http.request<Result<T>>("get", "/api/v1/" + path, {
    params
  });
  if (!result.success) throw new Error(result.message);
  return result.data;
}
export async function write(
  method: "post" | "patch" | "delete" | "put",
  path: string,
  data?: object,
  version?: number
) {
  // CSRF 是独立请求，取得请求头期间若已换账号，不得沿用旧表单。
  const generation = localStorage.getItem("studyflow-session");
  const headers: Record<string, string> = await csrfHeaders();
  if (
    !getToken() ||
    !generation ||
    generation !== localStorage.getItem("studyflow-session")
  )
    throw new Error("会话已切换");
  if (version !== undefined) headers["If-Match"] = '"' + version + '"';
  const result = await http.request<Result<{ id: string } | null>>(
    method,
    "/api/v1/" + path,
    { headers, data }
  );
  if (!result.success) throw new Error(result.message);
  return result.data?.id;
}
// 所有视图共享一个用户快照，按页拉取，避免只显示首屏 20 条。
async function pages<T>(path: string, params: object = {}) {
  const rows: T[] = [];
  for (let page = 1; ; page++) {
    const data = await read<Page<T>>(path, { ...params, page, size: 100 });
    rows.push(...data.items);
    if (!data.items.length || rows.length >= data.total) return rows;
  }
}
function task(row: Row): Task {
  return {
    id: row.id,
    version: row.version,
    group: row.groupId
      ? {
          id: row.groupId,
          name: row.groupName ?? "",
          assigneeName: row.assigneeName ?? "",
          assignee: row.assigneeId,
          frozen: !row.allowedActions.includes("update")
        }
      : undefined,
    title: row.title,
    description: row.description ?? "",
    categoryId: row.categoryId ?? undefined,
    listId: row.listId ? "list-" + row.listId : "inbox",
    tags: row.tags.map(id => "tag-" + id),
    steps: row.steps,
    manual: row.progress,
    progressNote: row.progressNote ?? undefined,
    completedAt: row.completedAt ? Date.parse(row.completedAt) : undefined,
    due: row.dueDate ?? undefined,
    time: row.dueTime ?? undefined,
    trashed: !!row.deletedAt,
    history: [],
    comments: []
  };
}
export type Scope = {
  view: string;
  groupId?: string;
  filter?: TaskFilterValues;
  from?: string;
  to?: string;
};
export const readCounts = () => read<Record<string, number>>("tasks/counts");
export async function readTasks({ view, groupId, filter: q, from, to }: Scope) {
  if (view === "calendar") {
    const days = await read<Record<string, Row[]>>("tasks/calendar", {
      from,
      to
    });
    return Object.values(days).flat().map(task);
  }
  if (view === "groups")
    return groupId && /^[1-9]\d*$/.test(groupId)
      ? (await pages<Row>("groups/" + groupId + "/tasks")).map(task)
      : [];
  if (view === "manage") return [];
  const status: Record<string, string> = {
    未开始: "NOT_STARTED",
    进行中: "IN_PROGRESS",
    已完成: "COMPLETED"
  };
  const list = view.startsWith("list-") ? view : q?.listId;
  const tag = view.startsWith("tag-") ? view : q?.tagId;
  const params = {
    view:
      list === "inbox" && view === "search"
        ? "inbox"
        : view.startsWith("list-") || view.startsWith("tag-")
          ? "all"
          : view,
    keyword: q?.keyword || undefined,
    categoryId: q?.categoryId || undefined,
    listId: list?.startsWith("list-") ? list.slice(5) : undefined,
    tagId: tag?.startsWith("tag-") ? tag.slice(4) : undefined,
    status: status[q?.status ?? ""],
    from: q?.range?.[0],
    to: q?.range?.[1]
  };
  return (await pages<Row>("tasks", params)).map(task);
}
export async function readDetail(id: string) {
  const [row, records, comments] = await Promise.all([
    read<Row>("tasks/" + id),
    pages<Change>("tasks/" + id + "/history"),
    pages<{
      authorId: string;
      nickname: string;
      avatar: string | null;
      body: string;
      createdAt: string;
    }>("tasks/" + id + "/comments")
  ]);
  const result = task(row);
  result.comments = comments.map(c => ({
    at: Date.parse(c.createdAt),
    authorId: c.authorId,
    name: c.nickname,
    avatar: c.avatar ?? "",
    content: c.body
  }));
  result.history = records.map(
    (r): ProgressRecord => ({
      at: Date.parse(r.createdAt),
      from: r.fromProgress,
      to: r.toProgress,
      note: r.note ?? undefined
    })
  );
  return result;
}
export const readCategories = () => read<Category[]>("categories");
export async function readLabels(
  kind: CollectionKind
): Promise<TaskMenuItem[]> {
  const list = kind === "lists";
  return (await read<Label[]>(kind)).map(row => ({
    id: (list ? "list-" : "tag-") + row.id,
    total: row.total,
    version: row.version,
    title: list ? row.name : "# " + row.name,
    created: new Date(row.createdAt).toLocaleDateString("sv-SE", {
      timeZone: "Asia/Shanghai"
    }),
    ...(list ? { icon: "folder", color: row.color } : {})
  }));
}
export function payload(draft: TaskDraft) {
  return {
    title: draft.title,
    description: draft.description,
    categoryId: draft.categoryId || null,
    listId: draft.listId?.startsWith("list-") ? draft.listId.slice(5) : null,
    dueDate: draft.due || null,
    dueTime: (draft.due && draft.time) || null,
    tagNames: draft.tagNames,
    steps: draft.steps.map(({ id, title, done }) => ({
      id: /^\d+$/.test(id) ? id : undefined,
      title,
      done
    }))
  };
}

interface GroupRow {
  version: number;
  id: string;
  name: string;
  description: string | null;
  enabled: boolean;
  myRole: "LEADER" | "MEMBER";
  inviteCode: string | null;
  total: number;
  done: number;
  memberCount: number;
}
interface MemberRow {
  id: string;
  username: string;
  nickname: string;
  avatar: string | null;
  role: string;
  enabled: boolean;
}
const person = (m: MemberRow) => ({
  id: m.id,
  username: m.username,
  name: m.nickname,
  avatar: m.avatar ?? "",
  leader: m.role === "LEADER",
  enabled: m.enabled
});
export async function readGroups(scope: Scope) {
  if (scope.view !== "groups") return [];
  const groups = await read<GroupRow[]>("groups");
  return Promise.all(
    groups.map(async g => {
      const members =
        scope.groupId === g.id ||
        (!scope.groupId &&
          groups.find(i => i.enabled && i.myRole === "LEADER")?.id === g.id)
          ? await read<MemberRow[]>("groups/" + g.id + "/members")
          : [];
      return {
        ...g,
        description: g.description ?? "",
        code: g.inviteCode ?? undefined,
        leader: g.myRole === "LEADER",
        members: members.map(person),
        rate: g.total ? Math.round((g.done * 100) / g.total) : 0
      };
    })
  );
}
export async function candidates(id: string, keyword: string) {
  return (
    await pages<MemberRow>("groups/" + id + "/candidates", { keyword })
  ).map(person);
}
