import { useUserStore } from "./modules/user";
import { computed, ref } from "vue";
import { createGroupSample, people } from "@/mocks/groups";
import { progress } from "./taskModel";
import { demoAccount, registered } from "@/mocks/registration";
export interface MaintenanceDraft {
  id: string;
  name: string;
  description: string;
  leader: string;
  enabled: boolean;
}
export function groupAccess(current: () => string, today: string) {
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
  return {
    platform: computed(() => ({
      leaders: new Set(data.value.groups.map(g => g.leader)),
      tasks: data.value.tasks
    })),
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
      }
    }
  };
}
