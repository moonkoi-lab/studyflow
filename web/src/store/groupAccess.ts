import { useUserStore } from "./modules/user";
import { computed, ref } from "vue";
import { createGroupSample, people } from "@/mocks/groups";
import { progress, type Task, type TaskDraft } from "./taskModel";
import { demoAccount, registered } from "@/mocks/registration";
export interface MaintenanceDraft {
  id: string;
  name: string;
  description: string;
  leader: string;
  enabled: boolean;
}
export function groupAccess(
  current: () => string,
  today: string,
  validCategory: (id: string) => boolean
) {
  const user = useUserStore();
  function person(id: string) {
    const p = people.find(p => p.id === id)!;
    const changes = user.profiles[id];
    return {
      id: p.id,
      name: changes?.name ?? p.name,
      avatar: changes?.avatar ?? p.avatar
    };
  }
  const data = ref<ReturnType<typeof createGroupSample>>(
    import.meta.env.DEV ? createGroupSample(today) : { groups: [], tasks: [] }
  );
  const mine = computed(() =>
    data.value.groups.filter(
      g => user.account?.enabled && g.members.includes(current())
    )
  );
  function managed(id: string) {
    return mine.value.find(
      g => g.enabled && g.id === id && g.leader === current()
    );
  }
  const groups = computed(() =>
    mine.value.map(g => ({
      id: g.id,
      name: g.name,
      description: g.description,
      enabled: g.enabled,
      leader: g.leader === current(),
      code: managed(g.id)?.code,
      members: g.members.map(id => ({
        ...person(id),
        leader: g.leader === id
      }))
    }))
  );
  const visible = computed(() =>
    data.value.tasks.filter(t => mine.value.some(g => g.id === t.group?.id))
  );
  function create(name: string, description: string) {
    return insert(name, description, current(), true);
  }
  function insert(
    name: string,
    description: string,
    leader: string,
    enabled: boolean
  ) {
    if (!name.trim() || !people.some(p => p.id === current() && p.enabled))
      return "请输入有效的小组名称";
    let code: string;
    do {
      code = Array.from(crypto.getRandomValues(new Uint8Array(6)), n =>
        (n % 36).toString(36)
      )
        .join("")
        .toUpperCase();
    } while (data.value.groups.some(g => g.code === code));
    data.value.groups.push({
      id: crypto.randomUUID(),
      name: name.trim(),
      description: description.trim(),
      leader,
      enabled,
      members: [leader],
      code
    });
  }
  function join(code: string) {
    const g = data.value.groups.find(g => g.code === code.trim().toUpperCase());
    if (!g?.enabled || !people.some(p => p.id === current() && p.enabled))
      return "邀请码无效";
    if (g.members.includes(current())) return "你已加入该小组";
    g.members.push(current());
  }
  function candidates(id: string) {
    const g = managed(id);
    return g
      ? people
          .filter(p => p.enabled && !g.members.includes(p.id))
          .map(p => person(p.id))
      : [];
  }
  function addMembers(id: string, ids: string[]) {
    const g = managed(id);
    if (!g) return "仅组长可操作";
    if (
      !ids.length ||
      new Set(ids).size !== ids.length ||
      ids.some(uid => !candidates(id).some(p => p.id === uid))
    )
      return "请选择尚未加入的用户";
    g.members.push(...ids);
  }
  function removeMember(id: string, uid: string) {
    const g = managed(id);
    if (!g || uid === g.leader || !g.members.includes(uid))
      return "不能移除此成员";
    if (
      visible.value.some(
        t => t.group?.id === id && t.group.assignee === uid && progress(t) < 100
      )
    )
      return "该成员仍有未完成任务，不能移除";
    g.members.splice(g.members.indexOf(uid), 1);
  }
  function assign(id: string, uid: string, draft: TaskDraft) {
    if (!validCategory(draft.categoryId)) return "请选择有效类别";
    const g = managed(id);
    if (
      !g ||
      !g.members.includes(uid) ||
      !people.some(p => p.id === uid && p.enabled)
    )
      return "仅组长可向当前组成员分配任务";
    if (!draft.title.trim() || draft.steps.some(s => !s.title.trim()))
      return "请检查任务名称和子项";
    const task: Task = {
      id: crypto.randomUUID(),
      title: draft.title.trim(),
      description: draft.description.trim(),
      categoryId: draft.categoryId || undefined,
      due: draft.due || undefined,
      time: (draft.due && draft.time) || undefined,
      group: { id, assignee: uid },
      listId: "",
      tags: [],
      steps: draft.steps.map(s => ({
        id: crypto.randomUUID(),
        title: s.title.trim(),
        done: false
      })),
      manual: 0,
      history: [],
      comments: []
    };
    data.value.tasks.unshift(task);
  }
  return {
    visible,
    platform: computed(() => ({
      leaders: new Set(data.value.groups.map(g => g.leader)),
      tasks: data.value.tasks
    })),
    hasTask: (id: string) => data.value.tasks.some(t => t.id === id),
    api: {
      managedGroups: computed(() =>
        user.canAdmin
          ? data.value.groups.map(g => {
              const rows = data.value.tasks.filter(
                t => !t.trashed && t.group?.id === g.id
              );
              return {
                id: g.id,
                name: g.name,
                description: g.description,
                enabled: g.enabled,
                leader: g.leader,
                leaderName: person(g.leader).name,
                members: g.members.map(id => ({ id, name: person(id).name })),
                count: rows.length,
                done: rows.filter(t => progress(t) === 100).length
              };
            })
          : []
      ),
      maintainGroup({
        id,
        name,
        description,
        leader,
        enabled
      }: MaintenanceDraft) {
        if (!user.canAdmin || !name.trim() || typeof enabled !== "boolean")
          return false;
        const g = data.value.groups.find(g => g.id === id);
        if (
          !people.some(p => p.id === leader && p.enabled) ||
          (!demoAccount(leader) && !registered(leader) && g?.leader !== leader)
        )
          return false;
        if (!id) return !insert(name, description, leader, enabled);
        if (!g || !g.members.includes(leader)) return false;
        Object.assign(g, {
          name: name.trim(),
          description: description.trim(),
          leader,
          enabled
        });
        for (const t of data.value.tasks)
          if (t.group?.id === id) t.group.frozen = !enabled;
        return true;
      },
      groupAccessStatus(id: string, manage: boolean) {
        const g = data.value.groups.find(g => g.id === id);
        if (!g) return "missing";
        return g.members.includes(current()) &&
          (!manage || (g.enabled && g.leader === current()))
          ? "allowed"
          : "denied";
      },
      groups,
      create,
      join,
      candidates,
      addMembers,
      removeMember,
      assign,
      memberName: (id: string) => person(id).name
    }
  };
}
