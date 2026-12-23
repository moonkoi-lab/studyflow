import type { Reward } from "@/api/focus";

export interface Hat extends Reward {
  x: number;
  y: number;
  angle: number;
}
// 原图含透明边，碰撞半径取画布的 32%。以圆心为坐标，y 从容器底部向上。
export function pile(rewards: Reward[], width: number, height: number) {
  const hats: Hat[] = [];
  if (!width || !height) return hats;
  for (const reward of [...rewards].reverse()) {
    const { size, seed } = reward;
    const radius = size * 0.32;
    const min = size / 2,
      max = width - min;
    if (min > max) continue;
    const angle = ((seed >>> 0) % 91) - 45;
    const preferred = Math.min(
      max,
      min + 16 + hats.length * 51 + ((seed >>> 8) % 30)
    );
    let best: Hat | undefined,
      cost = Infinity;
    // 比较多个竖直落点。两圆相切时的垂直间距由勾股定理得到。
    for (let n = 0; n < 26; n++) {
      const x =
        n === 0
          ? preferred
          : min +
            ((Math.imul(seed + n, 2654435761) >>> 0) / 4294967296) *
              (max - min);
      let y = size * 0.38 + ((seed >>> 5) % 6);
      for (const h of hats) {
        const distance = radius + h.size * 0.32;
        const dx = x - h.x;
        if (Math.abs(dx) < distance)
          y = Math.max(y, h.y + Math.sqrt(distance ** 2 - dx ** 2));
      }
      if (y + size * 0.42 > height) continue;
      const score = y + Math.abs(preferred - x) * 1.1;
      if (score < cost) {
        best = { ...reward, x, y, angle };
        cost = score;
      }
    }
    if (!best) {
      // 保留连续的最新一批，空间不足时移出最早的奖励，按相同种子重排。
      if (hats.length)
        return pile(rewards.slice(0, rewards.length - 1), width, height);
      continue;
    }
    hats.push(best);
  }
  return hats;
}
