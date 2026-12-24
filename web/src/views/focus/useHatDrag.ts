import { watch, type Ref } from "vue";
import { gsap } from "gsap";
import { Draggable } from "gsap/Draggable";
import type { Hat } from "./pile";
import { bindHatMotion } from "./hatMotion";
import { step, type Body } from "./hatPhysics";

gsap.registerPlugin(Draggable);

export function useHatDrag(
  box: Ref<HTMLElement | undefined>,
  hats: Ref<Hat[]>,
  width: Ref<number>,
  height: Ref<number>
) {
  let celebrate: ((delay: number) => void) | undefined;
  const reduced = matchMedia("(prefers-reduced-motion: reduce)");
  // 后端定时校准会返回新的数组。只在奖励或容器发生实际变化时重绑，避免打断拖动。
  watch(
    [width, height, () => JSON.stringify(hats.value.map(h => [h.id, h.size]))],
    (_, __, cleanup) => {
      const area = box.value;
      if (!area || !hats.value.length) return;
      const width = area.clientWidth,
        height = area.clientHeight;
      const images = Array.from(
        area.querySelectorAll<HTMLImageElement>("[data-hat]")
      );
      const handles: Draggable[] = [];
      const nodes = Array.from(area.querySelectorAll<HTMLElement>(".hat"));
      const motion = bindHatMotion(area, nodes);
      celebrate = motion.celebrate;
      let quiet = 0;
      let moving = false;
      const bodies = hats.value.map((hat, i) => {
        const node = nodes[i],
          half = hat.size / 2;
        node.classList.remove("held");
        images[i].style.rotate = "0deg";
        const body: Body & { lastMove: number } = {
          lastMove: 0,
          x: hat.x,
          y: height - hat.y,
          vx: 0,
          vy: 0,
          size: hat.size,
          held: false
        };
        gsap.set(node, { x: body.x - half, y: body.y - half });

        let dragged = false;
        const drag = Draggable.create(node, {
          type: "x,y",
          cursor: "grab",
          activeCursor: "grabbing",
          bounds: {
            minX: 0,
            maxX: width - hat.size,
            minY: 0,
            maxY: height - hat.size * 0.88
          },
          edgeResistance: 1,
          zIndexBoost: false,
          onClick() {
            motion.jump(i);
          },
          onPress() {
            motion.press(i);
            dragged = false;
            body.held = true;
            body.vx = body.vy = 0;
            body.lastMove = performance.now();
            node.classList.add("held");
            images[i]
              .getAnimations()
              .filter(a => !(a instanceof CSSTransition))
              .forEach(animation => animation.cancel());
          },
          onDrag(this: Draggable) {
            dragged = true;
            const now = performance.now();
            const dt = Math.max(8, now - body.lastMove) / 1000;
            const limit = gsap.utils.clamp(-1150, 1150);
            body.vx = limit((this.x + half - body.x) / dt);
            body.vy = limit((this.y + half - body.y) / dt);
            body.x = this.x + half;
            body.y = this.y + half;
            body.lastMove = now;
            if (!reduced.matches) wake();
          },
          onRelease() {
            node.classList.remove("held");
            body.held = false;
            // 轻点只播放内层弹跳，不唤醒整堆静止的帽子。
            if (!dragged && !moving) return;
            // 停住再松开只垂直下落，快速松开才携带抛掷速度。
            if (performance.now() - body.lastMove > 85 || reduced.matches)
              body.vx = body.vy = 0;
            if (reduced.matches) {
              for (let n = 0; n < 150; n++)
                step(bodies, width, height, 1 / 120);
              render();
            } else wake();
          }
        })[0];
        handles.push(drag);
        return body;
      });

      function render() {
        bodies.forEach((b, i) => {
          if (!b.held)
            gsap.set(nodes[i], { x: b.x - b.size / 2, y: b.y - b.size / 2 });
          images[i].style.rotate = reduced.matches
            ? "0deg"
            : gsap.utils.clamp(-20, 20, b.vx * 0.023) + "deg";
        });
      }
      function wake() {
        quiet = 0;
        if (moving) return;
        moving = true;
        gsap.ticker.add(frame);
      }
      function frame(_time: number, delta: number) {
        // 限制后台切回时的步长，高速抛掷拆成短步，避免一帧穿过另一顶帽子。
        for (const b of bodies) {
          if (b.held && performance.now() - b.lastMove > 85) b.vx = b.vy = 0;
        }
        const dt = Math.min(40, delta) / 1000;
        const count = Math.max(1, Math.ceil(dt * 120));
        for (let i = 0; i < count; i++) step(bodies, width, height, dt / count);
        render();
        quiet = bodies.every(b => b.held || Math.hypot(b.vx, b.vy) < 12)
          ? quiet + dt
          : 0;
        if (quiet > 0.2) {
          moving = false;
          for (const b of bodies) b.vx = b.vy = 0;
          render();
          gsap.ticker.remove(frame);
        }
      }
      cleanup(() => {
        celebrate = undefined;
        motion.dispose();
        handles.forEach(d => d.kill());
        gsap.ticker.remove(frame);
      });
    },
    { flush: "post" }
  );
  return (delay: number) => celebrate?.(delay);
}
