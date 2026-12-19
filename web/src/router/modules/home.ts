import {
  primaryNavigationItems,
  accountNavigationItems
} from "@/layout/components/primary-navigation/navigation";
const Layout = () => import("@/layout/index.vue");
const Placeholder = () => import("@/views/navigation-placeholder/index.vue");

export default {
  path: "/",
  name: "Home",
  component: Layout,
  redirect: "/welcome",
  meta: {
    icon: "ep/home-filled",
    title: "首页",
    rank: 0
  },
  children: [
    ...primaryNavigationItems.map(item => ({
      path: item.path,
      name: item.name,
      component: ["tasks", "search", "calendar"].includes(item.id)
        ? () => import("@/views/welcome/index.vue")
        : item.id === "groups"
          ? () => import("@/views/groups/index.vue")
          : item.id === "statistics"
            ? () => import("@/views/statistics/index.vue")
            : item.id === "announcements"
              ? () => import("@/views/announcements/index.vue")
              : Placeholder,
      meta: {
        title: item.title,
        roles: item.roles,
        activePath: item.path,
        primaryNavigation: true
      }
    })),
    ...accountNavigationItems.map(item => ({
      path: item.path,
      name: item.name,
      component: () => import("@/views/settings/index.vue"),
      meta: { title: item.title, showLink: false, primaryNavigation: true }
    }))
  ]
} satisfies RouteConfigsTable;
