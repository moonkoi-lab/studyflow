<script setup lang="ts">
import UserAvatar from "@/components/UserAvatar.vue";
import { computed, ref } from "vue";
import Switch from "~icons/lucide/arrow-left-right";
import Settings from "~icons/lucide/settings";
import Logout from "~icons/lucide/log-out";
import Clock from "~icons/lucide/clock";
import Grid3x3 from "~icons/lucide/grid-3x3";
import type { NavigationUser, PrimaryNavigationItem } from "./navigation";
import refreshIcon from "@/assets/navigation/refresh.svg?url";

defineOptions({ name: "StudyFlowPrimaryNavigation" });

const props = defineProps<{
  items: PrimaryNavigationItem[];
  user: NavigationUser;
  activePath: string;
  canAdmin: boolean;
}>();

const emit = defineEmits<{
  navigate: [path: string];
  refresh: [];
  logout: [];
}>();

const inAdmin = computed(() => props.activePath === "/admin");
const accountOpen = ref(false);
const mainItems = computed(() =>
  props.items.filter(item => item.placement === "main")
);
const bottomItems = computed(() =>
  props.items.filter(item => item.placement === "bottom")
);

function handleAccount(command: string) {
  if (command === "logout") emit("logout");
  else emit("navigate", command);
}
</script>

<template>
  <nav class="studyflow-navigation" aria-label="一级导航">
    <div class="studyflow-navigation__top">
      <el-dropdown
        trigger="click"
        placement="right-start"
        :popper-options="{
          modifiers: [{ name: 'offset', options: { offset: [1, 13] } }]
        }"
        :show-arrow="false"
        popper-class="studyflow-account-popper"
        @command="handleAccount"
        @visible-change="accountOpen = $event"
      >
        <el-button
          class="studyflow-navigation__avatar"
          aria-label="用户菜单"
          aria-haspopup="menu"
          :aria-expanded="accountOpen"
        >
          <UserAvatar :size="34" :src="user.avatar" :alt="user.name">
            {{ user.name.slice(0, 1) }}
          </UserAvatar>
        </el-button>
        <template #dropdown>
          <div class="studyflow-account">
            <div class="studyflow-account__identity">
              <UserAvatar :size="34" :src="user.avatar" :alt="user.name">
                {{ user.name.slice(0, 1) }}
              </UserAvatar>
              <div class="studyflow-account__text">
                <strong>{{ user.name }}</strong>
                <span>{{ user.roleLabel }}</span>
              </div>
            </div>
            <div class="studyflow-account-space" />
            <el-dropdown-menu class="studyflow-account__menu">
              <el-dropdown-item
                v-if="canAdmin"
                :command="inAdmin ? '/welcome' : '/admin'"
              >
                <Switch />{{ inAdmin ? "切换至学习者端" : "切换至管理后台" }}
              </el-dropdown-item>
              <el-dropdown-item
                :command="inAdmin ? '/admin/settings' : '/settings'"
                ><Settings />个人设置</el-dropdown-item
              >
              <el-dropdown-item
                divided
                command="logout"
                class="studyflow-account__logout"
              >
                <Logout />退出登录
              </el-dropdown-item>
            </el-dropdown-menu>
          </div>
        </template>
      </el-dropdown>

      <el-menu
        class="studyflow-navigation__menu"
        :default-active="activePath"
        aria-label="主要功能"
        @select="emit('navigate', $event)"
      >
        <el-tooltip
          v-for="item in mainItems"
          :key="item.id"
          :content="item.title"
          placement="right"
          :show-after="300"
          :hide-after="0"
        >
          <el-menu-item
            :index="item.path"
            :aria-label="item.title"
            :aria-current="activePath === item.path ? 'page' : undefined"
            tabindex="0"
            @keydown.enter.prevent="emit('navigate', item.path)"
            @keydown.space.prevent="emit('navigate', item.path)"
          >
            <component
              :is="item.id === 'focus' ? Clock : Grid3x3"
              v-if="item.id === 'admin' || item.id === 'focus'"
              class="studyflow-navigation__line-icon"
              :class="{ 'is-active': activePath === item.path }"
              aria-hidden="true"
            />
            <img
              v-else
              :src="activePath === item.path ? item.activeIcon : item.icon"
              alt=""
              width="21"
              height="21"
              aria-hidden="true"
            />
          </el-menu-item>
        </el-tooltip>
      </el-menu>
    </div>

    <div class="studyflow-navigation__bottom">
      <el-tooltip
        content="刷新"
        placement="right"
        :show-after="300"
        :hide-after="0"
      >
        <el-button
          class="studyflow-navigation__refresh"
          aria-label="刷新"
          @click="emit('refresh')"
        >
          <img
            :src="refreshIcon"
            alt=""
            width="21"
            height="21"
            aria-hidden="true"
          />
        </el-button>
      </el-tooltip>
      <el-menu
        v-if="bottomItems.length"
        class="studyflow-navigation__menu"
        :default-active="activePath"
        aria-label="通知入口"
        @select="emit('navigate', $event)"
      >
        <el-tooltip
          v-for="item in bottomItems"
          :key="item.id"
          :content="item.title"
          placement="right"
          :show-after="300"
          :hide-after="0"
        >
          <el-menu-item
            :index="item.path"
            :aria-label="item.title"
            :aria-current="activePath === item.path ? 'page' : undefined"
            tabindex="0"
            @keydown.enter.prevent="emit('navigate', item.path)"
            @keydown.space.prevent="emit('navigate', item.path)"
          >
            <img
              :src="activePath === item.path ? item.activeIcon : item.icon"
              alt=""
              width="21"
              height="21"
              aria-hidden="true"
            />
          </el-menu-item>
        </el-tooltip>
      </el-menu>
    </div>
  </nav>
</template>

<style scoped lang="scss">
.studyflow-navigation {
  --navigation-brand: #2372f7;
  --navigation-icon: #afc1ff;
  --navigation-hover: rgb(255 255 255 / 12%);

  display: flex;
  flex: 0 0 48px;
  flex-direction: column;
  align-items: center;
  justify-content: space-between;
  width: 48px;
  height: 100%;
  min-height: 430px;
  padding: 6px;
  background: var(--navigation-brand);

  &__top,
  &__bottom {
    display: flex;
    flex-shrink: 0;
    flex-direction: column;
    align-items: center;
    width: 36px;
  }

  &__top {
    gap: 9px;
  }

  &__bottom {
    gap: 7px;
    height: 106px;
  }

  &__menu.el-menu {
    --el-menu-base-level-padding: 0px;

    display: flex;
    flex-direction: column;
    gap: 9px;
    width: 34px;
    background: transparent;
    border: 0;
  }

  :deep(.el-menu-item),
  &__refresh.el-button,
  &__avatar.el-button {
    display: flex;
    flex: 0 0 34px;
    align-items: center;
    justify-content: center;
    width: 34px;
    height: 34px;
    padding: 0;
    margin: 0;
    background: transparent;
    border: 0;
    border-radius: 7px;
    transition: background-color 120ms ease;

    &:hover {
      background: var(--navigation-hover);
    }

    &:focus-visible {
      outline: 2px solid white;
      outline-offset: 2px;
    }
  }

  &__avatar.el-button {
    border-radius: 50%;
  }

  :deep(.el-menu-item.is-active) {
    background: white;
  }

  :deep(.el-avatar) {
    flex-shrink: 0;
  }

  img {
    display: block;
    flex-shrink: 0;
  }

  &__line-icon {
    flex-shrink: 0;
    width: 18px;
    height: 18px;
    color: var(--navigation-icon);
    stroke-width: 1.75;

    &.is-active {
      color: var(--navigation-brand);
    }

    :deep(*) {
      stroke-width: inherit;
    }
  }
}
</style>

<style lang="scss">
/* Teleport 弹层只在专属类名下覆盖，避免污染其他页面。 */
.studyflow-account-popper.el-popper {
  padding: 0;
  border: 1px solid #e6eaf2;
  border-radius: 9px;
  box-shadow: none;

  .studyflow-account {
    box-sizing: border-box;
    width: 226px;
    padding: 13px;
    color: #20232a;

    .studyflow-account__identity {
      margin-bottom: 10px;
    }

    .studyflow-account-space {
      height: 5px;
      margin: 5px 0;
      border-top: 1px solid #e6eaf2;
    }

    &__identity {
      display: flex;
      gap: 10px;
      align-items: center;
      height: 44px;
      margin-bottom: 10px;
    }

    &__text {
      display: flex;
      flex: 1;
      flex-direction: column;
      gap: 4px;
      min-width: 0;
      font-size: 14px;

      strong {
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }

      span {
        font-size: 12px;
        color: #8491a3;
      }
    }

    &__menu {
      display: flex;
      flex-direction: column;
      gap: 10px;
      padding: 10px 0 0;

      svg {
        width: 16px;
        height: 16px;
        margin-right: 10px;
      }

      svg * {
        stroke-width: 1.75;
      }
    }

    .el-dropdown-menu__item--divided {
      margin: 0;
      border-top: 1px solid #eaecf1;
    }

    .el-dropdown-menu__item {
      height: 34px;
      padding: 6px;
      font-size: 14px;
      line-height: 22px;
      color: #20232a;
    }

    .studyflow-account__logout {
      color: #f56c6c;
    }
  }
}
</style>
