// 物理坐标使用容器左上角为原点，位置取帽子中心，速度单位为像素/秒。
export interface Body {
  x: number;
  y: number;
  vx: number;
  vy: number;
  size: number;
  held: boolean;
}

function constrain(body: Body, width: number, height: number) {
  const edge = body.size / 2;
  const floor = height - body.size * 0.38;
  if (body.x < edge || body.x > width - edge) {
    body.x = Math.max(edge, Math.min(body.x, width - edge));
    body.vx *= -0.4;
  }
  if (body.y < edge) {
    body.y = edge;
    body.vy = Math.abs(body.vy) * 0.3;
  }
  if (body.y >= floor) {
    body.y = floor;
    body.vy = body.vy > 65 ? -body.vy * 0.28 : 0;
  }
}

function collide(a: Body, b: Body) {
  const dx = b.x - a.x,
    dy = b.y - a.y;
  // 与 pile.ts 一样扣除 PNG 透明边。拖住的帽子跟随指针，只推动另一顶。
  const reach = (a.size + b.size) * 0.32;
  if (dx * dx + dy * dy >= reach * reach || (a.held && b.held)) return;
  const length = Math.hypot(dx, dy);
  const nx = length ? dx / length : 1,
    ny = length ? dy / length : 0;
  const wa = a.held ? 0 : 1 / a.size ** 2;
  const wb = b.held ? 0 : 1 / b.size ** 2;
  const share = wa / (wa + wb);
  const overlap = reach - length;
  a.x -= nx * overlap * share;
  a.y -= ny * overlap * share;
  b.x += nx * overlap * (1 - share);
  b.y += ny * overlap * (1 - share);
  // 只在相互靠近时交换法线方向的速度，低速接触时不反弹。
  const speed = (a.vx - b.vx) * nx + (a.vy - b.vy) * ny;
  if (speed <= 0) return;
  const impulse = speed * (speed > 65 ? 1.28 : 1);
  a.vx -= nx * impulse * share;
  a.vy -= ny * impulse * share;
  b.vx += nx * impulse * (1 - share);
  b.vy += ny * impulse * (1 - share);
}

export function step(
  bodies: Body[],
  width: number,
  height: number,
  dt: number
) {
  for (const body of bodies) {
    if (body.held) continue;
    body.vy += 1500 * dt;
    // 摩擦按经过时间衰减，只计算一次，避免碰撞迭代次数改变抛掷距离。
    const grounded = body.y >= height - body.size * 0.38 - 0.1;
    body.vx *= Math.exp(-dt * (grounded ? 6 : 0.65));
    body.x += body.vx * dt;
    body.y += body.vy * dt;
  }
  // 多次解算接触，使上层的压力传递至下层，减少密集堆叠时的穿透。
  for (let pass = 0; pass < 4; pass++) {
    for (let i = 0; i < bodies.length; i++) {
      for (let j = i + 1; j < bodies.length; j++) collide(bodies[i], bodies[j]);
    }
    for (const body of bodies) if (!body.held) constrain(body, width, height);
  }
}
