import {
  primaryNavigationItems,
  accountNavigationItems
} from "@/layout/components/primary-navigation/navigation";
import { adminPages } from "../adminPages";
const Layout = () => import("@/layout/index.vue");

const placeholder = () => import("@/views/navigation-placeholder/index.vue");
const Admin = !import.meta.env.DEV
  ? placeholder
  : () => import("@/views/admin/index.vue");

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
        : !import.meta.env.DEV
          ? placeholder
          : item.id === "groups"
            ? () => import("@/views/groups/index.vue")
            : item.id === "statistics"
              ? () => import("@/views/statistics/index.vue")
              : item.id === "announcements"
                ? () => import("@/views/announcements/index.vue")
                : Admin,
      meta: {
        title: item.title,
        roles: item.roles,
        activePath: item.path,
        primaryNavigation: true
      }
    })),
    ...adminPages.slice(1).map(page => ({
      path: page.path,
      name: page.name,
      component: Admin,
      meta: {
        title: page.text,
        roles: ["admin"],
        activePath: "/admin",
        primaryNavigation: true
      }
    })),
    ...accountNavigationItems.map(item => ({
      path: item.path,
      name: item.name,
      component: !import.meta.env.DEV
        ? placeholder
        : () => import("@/views/settings/index.vue"),
      meta: { title: item.title, showLink: false, primaryNavigation: true }
    }))
  ]
} satisfies RouteConfigsTable;
