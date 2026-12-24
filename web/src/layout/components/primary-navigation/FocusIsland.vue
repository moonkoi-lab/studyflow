<script setup lang="ts">
import { computed, onMounted, onBeforeUnmount, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { gsap } from "gsap";
import { useFocusStore } from "@/store/modules/focus";
import runningDot from "@/assets/focus/running.svg?url";
import pausedDot from "@/assets/focus/paused.svg?url";

const focus = useFocusStore();
const route = useRoute(),
  router = useRouter();
const expanded = ref(false);
const paused = computed(() => focus.session?.state === "PAUSED");
const label = computed(() => (paused.value ? "已暂停" : "专注中"));
const dot = computed(() => (paused.value ? pausedDot : runningDot));
const island = ref<HTMLElement>();
const compact = ref<HTMLElement>();
const details = ref<HTMLElement>();
const motion = window.matchMedia("(prefers-reduced-motion: reduce)");
let timeline: gsap.core.Timeline;

function animate() {
  // 同一条时间线原位反向，连续点击无需重建动画。只监听展开状态，秒数更新不触发动效。
  if (motion.matches) timeline.pause().progress(expanded.value ? 1 : 0);
  else if (expanded.value) timeline.play();
  else timeline.reverse();
}
function outside(e: PointerEvent) {
  if (!e.composedPath().includes(island.value!)) expanded.value = false;
}
function escape(e: KeyboardEvent) {
  if (e.key === "Escape" && expanded.value && !e.defaultPrevented) {
    expanded.value = false;
    island.value?.querySelector("button")?.focus({ preventScroll: true });
  }
}
watch(expanded, animate);
watch(
  () => route.fullPath,
  () => {
    expanded.value = false;
  }
);
onMounted(() => {
  // 锚点由 CSS 固定，GSAP 仅改变盒子尺寸与内部图层，计时和奖励仍由 Store 负责。
  timeline = gsap
    .timeline({ paused: true })
    .to(
      island.value!,
      {
        width: 244,
        height: 104,
        borderRadius: 22,
        duration: 0.26,
        ease: "back.out(0.65)"
      },
      0
    )
    .to(
      compact.value!,
      { opacity: 0, y: -5, duration: 0.11, ease: "power1.in" },
      0
    )
    .fromTo(
      details.value!,
      { opacity: 0, y: 7 },
      { opacity: 1, y: 0, duration: 0.17, ease: "power2.out" },
      0.09
    );
  motion.addEventListener("change", animate);
  document.addEventListener("pointerdown", outside, true);
  document.addEventListener("keydown", escape);
});
onBeforeUnmount(() => {
  timeline?.kill();
  motion.removeEventListener("change", animate);
  document.removeEventListener("pointerdown", outside, true);
  document.removeEventListener("keydown", escape);
});
</script>

<template>
  <aside
    ref="island"
    class="focus-island"
    :class="{ expanded, paused }"
    aria-label="专注快捷操作"
  >
    <el-button
      class="toggle"
      text
      :aria-expanded="expanded"
      :aria-label="
        (expanded ? '收起' : '展开') +
        '专注快捷操作，' +
        label +
        ' ' +
        focus.remaining
      "
      @click="expanded = !expanded"
    >
      <span ref="compact" class="compact"
        ><img :src="dot" alt="" />{{ label }}<i /><strong>{{
          focus.remaining
        }}</strong></span
      >
    </el-button>
    <div ref="details" class="details" :inert="!expanded">
      <div class="summary">
        <img :src="dot" alt="" />
        <span
          ><b>{{ label }}</b
          ><small>{{ focus.session?.minutes }} 分钟</small></span
        >
        <strong>{{ focus.remaining }}</strong>
      </div>
      <el-progress
        :percentage="focus.progress"
        :show-text="false"
        :stroke-width="4"
        color="#448aff"
      />
      <div class="shortcuts">
        <el-button
          :disabled="focus.busy"
          @click="
            focus.failed
              ? focus.sync()
              : focus.submit(paused ? 'resume' : 'pause')
          "
          >{{
            focus.failed ? "重新同步" : paused ? "继续专注" : "暂停"
          }}</el-button
        >
        <el-button type="primary" @click="router.push('/focus')"
          >返回专注</el-button
        >
      </div>
    </div>
  </aside>
</template>
<style scoped lang="scss">
.focus-island {
  --state-color: #3269b0;
  --angle: 160.286deg;

  position: fixed;
  top: 24px;
  left: 50%;
  z-index: 1000;
  width: 170px;
  max-width: calc(100vw - 16px);
  height: 34px;
  overflow: hidden;
  font:
    12px/1.4 "StudyFlow Focus",
    "Noto Sans SC",
    sans-serif;
  white-space: nowrap;
  background: linear-gradient(var(--angle), #eef6ff 11.194%, #d6e8ff 85.821%);
  border-radius: 17px;
  box-shadow:
    0 3px 10px #2364d224,
    inset 0 0 0 1px #c5deff;
  transform: translateX(-50%);

  &.expanded {
    --angle: 142.632deg;
    --state-color: #2463b9;
  }

  &.paused {
    --state-color: #647d9f;

    background: linear-gradient(var(--angle), #f2f6fc 11.194%, #e2eaf6 85.821%);
    box-shadow:
      0 3px 10px #2364d224,
      inset 0 0 0 1px #d7e2f1;
  }

  img {
    width: 6px;
    height: 6px;
  }

  strong {
    font-weight: 700;
    font-variant-numeric: tabular-nums;
    color: #174eaa;
  }

  .toggle.el-button {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
    padding: 0;
    font: inherit;
    color: var(--state-color);
    outline-offset: -3px;
    background: transparent;
    border: 0;
    border-radius: inherit;
  }

  .compact {
    position: absolute;
    top: 0;
    left: 0;
    display: flex;
    gap: 8px;
    align-items: center;
    justify-content: center;
    width: 100%;
    height: 34px;

    i {
      width: 1px;
      height: 14px;
      background: #8baddb73;
    }

    strong {
      font-size: 18px;
      line-height: 22px;
    }
  }

  .details {
    position: absolute;
    top: 10px;
    left: 50%;
    display: grid;
    gap: 7px;
    width: min(220px, calc(100vw - 40px));
    margin-left: max(-110px, calc(20px - 50vw));
    pointer-events: none;
    opacity: 0;
  }

  .summary {
    display: flex;
    gap: 6px;
    align-items: center;
    height: 28px;
    color: var(--state-color);

    span {
      display: grid;
      gap: 1px;
      line-height: 14px;
    }

    small {
      font-size: 10px;
      color: #6483b2;
    }

    strong {
      margin-left: auto;
      font-size: 23px;
      line-height: 28px;
    }
  }

  .el-progress {
    --el-fill-color-light: #bddaff;
  }

  .shortcuts {
    display: grid;
    grid-template-columns: 90fr 122fr;
    gap: 8px;
    align-items: center;
    height: 32px;

    .el-button {
      height: 30px;
      padding: 0;
      margin: 0;
      font: inherit;
      font-weight: 700;
      color: #1b56ad;
      background: #bfd9ff;
      border: 0;
      border-radius: 15px;
    }

    .el-button--primary {
      color: white;
      background: #2372f7;
    }
  }

  &.expanded .shortcuts {
    pointer-events: auto;
  }
}
</style>
