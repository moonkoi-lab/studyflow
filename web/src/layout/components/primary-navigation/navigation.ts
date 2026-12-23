/** 一级导航展示配置；roles 沿用现有前端守卫，不定义后端角色契约。 */
export interface PrimaryNavigationItem {
  id: string;
  title: string;
  path: string;
  name: string;
  icon: string;
  activeIcon: string;
  placement: "main" | "bottom";
  roles?: string[];
}

const asset = (name: string) =>
  new URL(`../../../assets/navigation/${name}.svg`, import.meta.url).href;

const menu = (
  id: string,
  title: string,
  path: string,
  name: string,
  placement: "main" | "bottom" = "main",
  roles?: string[]
): PrimaryNavigationItem => ({
  id,
  title,
  path,
  name,
  placement,
  roles,
  icon: id === "focus" ? "" : asset(id),
  activeIcon: id === "focus" ? "" : asset(id === "admin" ? id : `${id}-active`)
});

export const primaryNavigationItems: PrimaryNavigationItem[] = [
  menu("tasks", "学习任务", "/welcome", "Welcome"),
  menu("calendar", "学习日历", "/calendar", "StudyCalendar"),
  menu("focus", "专注", "/focus", "StudyFocus"),
  menu("groups", "小组协作", "/groups", "StudyGroups"),
  menu("admin", "管理后台", "/admin", "StudyAdmin", "main", ["admin"]),
  menu("statistics", "个人统计", "/statistics", "StudyStatistics"),
  menu("search", "搜索", "/search", "StudySearch"),
  menu(
    "announcements",
    "系统公告",
    "/announcements",
    "StudyAnnouncements",
    "bottom"
  )
];

export const accountNavigationItems = [
  { path: "/settings", name: "StudySettings", title: "个人设置" }
];

export function canAccessNavigation(
  item: Pick<PrimaryNavigationItem, "roles">,
  roles: readonly string[]
) {
  return !item.roles?.length || item.roles.some(role => roles.includes(role));
}

export interface NavigationUser {
  name: string;
  avatar: string;
  roleLabel: string;
}
