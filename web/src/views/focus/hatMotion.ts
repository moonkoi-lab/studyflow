import { gsap } from "gsap";
import { Physics2DPlugin } from "gsap/Physics2DPlugin";

gsap.registerPlugin(Physics2DPlugin);
const reduced = window.matchMedia("(prefers-reduced-motion: reduce)");

// 外层 .hat 的位移只由物理引擎控制。内层负责歪头和弹跳，图像保留原始掉落和旋转。
export function bindHatMotion(area: HTMLElement, nodes: HTMLElement[]) {
  const faces = nodes.map(node => node.querySelector<HTMLElement>(".face")!);
  const tilts = faces.map(face =>
    gsap.quickTo(face, "rotation", { duration: 0.23, ease: "power2.out" })
  );
  function follow(e: PointerEvent) {
    if (reduced.matches || e.pointerType !== "mouse") return;
    nodes.forEach((node, i) => {
      const rect = node.getBoundingClientRect();
      const dx = e.clientX - rect.left - rect.width / 2;
      const dy = e.clientY - rect.top - rect.height / 2;
      const distance = Math.hypot(dx, dy);
      const tilt =
        e.buttons || distance >= 150
          ? 0
          : 12 * Math.sin((dx / 150) * Math.PI) * (1 - distance / 150);
      tilts[i](tilt);
    });
  }
  function reset() {
    tilts.forEach(tilt => tilt(0));
  }
  function stop() {
    hops.forEach(t => t.kill());
    tilts.forEach(t => t.tween.pause());
    gsap.set(faces, { rotation: 0, y: 0, scaleX: 1, scaleY: 1 });
  }
  const hops = faces.map(face =>
    gsap
      .timeline({ paused: true })
      .to(face, { scaleX: 1.12, scaleY: 0.84, duration: 0.09 })
      .to(face, {
        y: -30,
        scaleX: 0.94,
        scaleY: 1.08,
        duration: 0.19,
        ease: "power2.out"
      })
      .to(face, {
        y: 0,
        scaleX: 1.08,
        scaleY: 0.89,
        duration: 0.19,
        ease: "power2.in"
      })
      .to(face, { scaleX: 1, scaleY: 1, duration: 0.23, ease: "back.out(2)" })
  );
  function jump(i: number) {
    if (!reduced.matches && !nodes[i].classList.contains("held"))
      hops[i].restart();
  }
  function press(i: number) {
    hops[i].pause(0);
    reset();
  }
  // 完成时按实际横向位置依次跳起，拖过的帽子也按当前位置参与。
  const wave: gsap.core.Tween[] = [];
  function celebrate(delay: number) {
    const order = nodes
      .map((node, i) => ({ i, left: node.getBoundingClientRect().left }))
      .sort((a, b) => a.left - b.left);
    const gap = Math.min(0.085, 1.1 / order.length);
    order.forEach(({ i }, n) =>
      wave.push(gsap.delayedCall(delay + gap * n, () => jump(i)))
    );
  }
  function keyboard(e: KeyboardEvent) {
    if (e.repeat || !["Enter", " "].includes(e.key)) return;
    const i = nodes.indexOf(e.target as HTMLElement);
    if (i >= 0) {
      e.preventDefault();
      jump(i);
    }
  }
  function preference() {
    if (!reduced.matches) return;
    hops.forEach(hop => hop.pause(0));
    tilts.forEach(t => t.tween.pause());
    gsap.set(faces, { rotation: 0 });
  }
  area.addEventListener("pointermove", follow);
  area.addEventListener("pointerleave", reset);
  area.addEventListener("keydown", keyboard);
  reduced.addEventListener("change", preference);
  return {
    celebrate,
    press,
    jump,
    dispose() {
      wave.forEach(t => t.kill());
      stop();
      tilts.forEach(t => t.tween.kill());
      area.removeEventListener("pointermove", follow);
      area.removeEventListener("pointerleave", reset);
      area.removeEventListener("keydown", keyboard);
      reduced.removeEventListener("change", preference);
    }
  };
}

// 星星只在新奖励落地时临时创建，所有粒子共用一条时间线，结束或打断后移除。
export function sparkle(hat: HTMLElement, template: SVGElement, delay: number) {
  const stars = Array.from({ length: 7 }, (_, i) => {
    const star = template.cloneNode(true) as SVGElement;
    star.style.color = ["#2372f7", "#ffb800", "#8bc1ff"][i % 3];
    hat.appendChild(star);
    return star;
  });
  const clear = () => stars.forEach(star => star.remove());
  const burst = gsap.timeline({ delay, onComplete: clear, onInterrupt: clear });
  stars.forEach((star, i) => {
    burst
      .set(star, { opacity: 1, scale: i % 2 ? 0.72 : 1 }, 0)
      .to(
        star,
        {
          physics2D: {
            velocity: 215 + (i % 3) * 38,
            angle: -160 + i * 23,
            gravity: 610
          },
          rotation: 135,
          duration: 0.72
        },
        0
      )
      .to(star, { opacity: 0, scale: 0, duration: 0.36 }, 0.36);
  });
  return burst;
}
