<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from "vue";
import cap from "@/assets/focus/cap.png";
import type { Reward } from "@/api/focus";
import { pile } from "./pile";

const props = defineProps<{ rewards: Reward[]; total: number }>();
const box = ref<HTMLElement>();
const width = ref(0),
  height = ref(0);
const hats = computed(() => pile(props.rewards, width.value, height.value));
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
  () => props.rewards,
  (rows, previous) => {
    const seen = new Set(previous.map(row => row.id));
    let delay = 0;
    for (const h of hats.value) {
      if (seen.has(h.id)) continue;
      const node = box.value?.querySelector<HTMLElement>(
        `[data-hat="${h.id}"]`
      );
      if (!node || matchMedia("(prefers-reduced-motion: reduce)").matches)
        continue;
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
      node.parentElement
        ?.querySelector(".bonus")
        ?.animate(
          [{ opacity: 0 }, { opacity: 1, offset: 0.45 }, { opacity: 0 }],
          { delay, duration: time * 1560 + 1200 }
        );
      delay += 250;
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
      <div v-if="!total" class="empty">
        <img :src="cap" alt="" width="72" height="72" />完成首次 25
        分钟专注，收获你的第一个学士帽
      </div>
      <div
        v-for="h in hats"
        :key="h.id"
        class="hat"
        :style="{
          left: h.x - h.size / 2 + 'px',
          bottom: h.y - h.size / 2 + 'px',
          width: h.size + 'px'
        }"
      >
        <img
          :data-hat="h.id"
          :src="cap"
          alt="学士帽"
          :style="{ transform: 'rotate(' + h.angle + 'deg)' }"
        />
        <strong class="bonus" aria-hidden="true">+1</strong>
      </div>
    </div>
  </section>
</template>
<style scoped lang="scss">
.collection {
  height: 360px;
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
  height: 280px;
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

.hat {
  position: absolute;
  aspect-ratio: 1;
  transition:
    bottom 0.35s,
    left 0.35s,
    width 0.35s;

  img {
    width: 100%;
    height: 100%;
  }

  .bonus {
    position: absolute;
    top: 8px;
    right: 0;
    opacity: 0;
  }
}
</style>
