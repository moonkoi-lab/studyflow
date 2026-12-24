<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from "vue";
import Star from "~icons/lucide/star";
import { sparkle } from "./hatMotion";
import cap from "@/assets/focus/cap.png";
import type { Reward } from "@/api/focus";
import { useHatDrag } from "./useHatDrag";
import { pile } from "./pile";

const props = defineProps<{
  rewards: Reward[];
  total: number;
  completedId?: string;
}>();
const box = ref<HTMLElement>();
const width = ref(0),
  height = ref(0);
const hats = computed(() => pile(props.rewards, width.value, height.value));
const celebrate = useHatDrag(box, hats, width, height);
let observer: ResizeObserver;
onMounted(() => {
  observer = new ResizeObserver(([entry]) => {
    width.value = entry.contentRect.width;
    height.value = entry.contentRect.height;
  });
  observer.observe(box.value!);
});
onUnmounted(() => observer.disconnect());
// 只在已挂载页面收到新编号时掉落，首次加载和窗口缩放保持静止。
watch(
  [() => props.rewards, () => props.completedId],
  ([rows, completed], [previous, lastCompleted], cleanup) => {
    if (matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    const bursts: ReturnType<typeof sparkle>[] = [];
    cleanup(() => bursts.forEach(b => b.kill()));
    let landing = 0;
    const seen = new Set(previous.map(row => row.id));
    let delay = 0;
    for (const h of hats.value) {
      if (seen.has(h.id)) continue;
      const node = box.value?.querySelector<HTMLElement>(
        `[data-hat="${h.id}"]`
      );
      if (!node) continue;
      const distance = height.value - h.y + h.size / 2;
      const time = Math.sqrt((2 * distance) / 1500);
      // 自由落体抵达碰撞面后按 0.28 的恢复系数反弹，第二次触地后停止。
      const frames: Keyframe[] = [];
      for (let i = 0; i <= 40; i++) {
        const t = i / 40;
        const y =
          t < 0.64
            ? -distance * (1 - (t / 0.64) ** 2)
            : (-distance * 0.28 ** 2 * 4 * (t - 0.64) * (1 - t)) / 0.36 ** 2;
        frames.push({
          transform: `translateY(${y}px) rotate(${h.angle + (1 - t) * (h.seed % 120)}deg)`
        });
      }
      node.animate(frames, { duration: time * 1560, delay, fill: "backwards" });
      const star = box.value?.querySelector<SVGElement>(".star");
      const hat = node.closest<HTMLElement>(".hat");
      landing = delay / 1000 + time;
      if (star && hat) bursts.push(sparkle(hat, star, landing));
      hat
        ?.querySelector(".bonus")
        ?.animate(
          [{ opacity: 0 }, { opacity: 1, offset: 0.45 }, { opacity: 0 }],
          { delay, duration: time * 1560 + 1200 }
        );
      delay += 250;
    }
    // 仅响应本页观察到的完成状态变化。首次进入、重复同步及提前结束不庆祝。
    if (completed && completed !== lastCompleted) {
      // 首次获奖时，等同一轮 DOM 更新中的拖动与动画绑定完成。
      void nextTick(() => celebrate(landing + 0.28));
    }
  },
  { flush: "post" }
);
</script>
<template>
  <section class="collection">
    <header>
      <h2>学士帽收集</h2>
      <span>每完成 25 分钟收获 1 个 &nbsp;·&nbsp; 专注越久，学士帽越大</span
      ><strong>已收获 {{ total }} 个</strong>
    </header>
    <div ref="box" class="pile">
      <Star class="star" aria-hidden="true" />
      <div v-if="!total" class="empty">
        <img :src="cap" alt="" width="72" height="72" />完成首次 25
        分钟专注，收获你的第一个学士帽
      </div>
      <div
        v-for="h in hats"
        :key="h.id"
        class="hat"
        role="button"
        tabindex="0"
        aria-label="让学士帽跳一下"
        :style="{
          width: h.size + 'px'
        }"
      >
        <div class="face">
          <img
            draggable="false"
            :data-hat="h.id"
            :src="cap"
            alt="学士帽"
            :style="{ transform: 'rotate(' + h.angle + 'deg)' }"
          />
        </div>
        <strong class="bonus" aria-hidden="true">+1</strong>
      </div>
    </div>
  </section>
</template>
<style scoped lang="scss">
.collection {
  display: flex;
  flex: 1 0 auto;
  flex-direction: column;
  padding: 19px;
  overflow: hidden;
  background: #f5f8fc;
  // border: 1px solid #dfe7f4;
  border-radius: 12px;

  header {
    display: flex;
    gap: 14px;
    align-items: center;
    height: 28px;
    font-size: 13px;
  }

  h2 {
    font-size: 16px;
    font-weight: 700;
    color: #20242a;
  }

  strong {
    margin-left: auto;
    font-size: 14px;
    color: #2372f7;
  }
}

.pile {
  position: relative;
  // 为最大号学士帽保留拖动空间，剩余高度随工作区伸缩。
  flex: 1 0 160px;
  margin-top: 12px;
  overflow: hidden;
}

.empty {
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: center;
  justify-content: center;
  height: 100%;

  img {
    opacity: 0.22;
  }
}

.star {
  position: absolute;
  top: 35%;
  left: 50%;
  width: 14px;
  height: 14px;
  pointer-events: none;
  opacity: 0;
  fill: currentcolor;
}

.face {
  width: 100%;
  height: 100%;
  pointer-events: none;
  transform-origin: 50% 83%;
}

.hat {
  position: absolute;
  top: 0;
  left: 0;
  aspect-ratio: 1;
  touch-action: none;
  user-select: none;

  @media (prefers-reduced-motion: no-preference) {
    &:hover img {
      scale: 1.08;
    }

    &.held img {
      scale: 1.15;
    }
  }

  img {
    width: 100%;
    height: 100%;
    pointer-events: none;
    transition:
      scale 160ms,
      filter 160ms;
  }

  &.held {
    z-index: 1;

    img {
      filter: drop-shadow(0 6px 6px #163d792e);
    }
  }

  .bonus {
    position: absolute;
    top: 8px;
    right: 0;
    opacity: 0;
  }
}
</style>
