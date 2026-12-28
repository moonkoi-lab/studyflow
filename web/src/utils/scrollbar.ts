/** 捕获不冒泡的 scroll 事件，分别管理每个滚动区，包含弹窗和表格。 */
export function setupScrollbars() {
  const timers = new Map<Element, number>();

  function onScroll(event: Event) {
    const target =
      event.target === document ? document.scrollingElement : event.target;
    if (!(target instanceof Element)) return;

    if (!timers.has(target)) target.classList.add("sf-scrolling");
    window.clearTimeout(timers.get(target));
    timers.set(
      target,
      window.setTimeout(() => {
        target.classList.remove("sf-scrolling");
        timers.delete(target);
      }, 800)
    );
  }

  document.addEventListener("scroll", onScroll, {
    capture: true,
    passive: true
  });
  return () => {
    document.removeEventListener("scroll", onScroll, true);
    timers.forEach((timer, target) => {
      window.clearTimeout(timer);
      target.classList.remove("sf-scrolling");
    });
    timers.clear();
  };
}
