/** 一次性浏览器验收可复跑脚本；依赖安装在临时目录，见本目录 README。 */
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const { chromium } = require("playwright");
const { PNG } = require("pngjs");
const output = __dirname;
const base = process.env.STUDYFLOW_URL || "http://localhost:8848";
const report = {
  date: new Date().toISOString(),
  viewport: { width: 1440, height: 784 },
  checks: [],
  roles: {},
  errors: [],
};
const check = (name) => report.checks.push(name);
const screenshot = (page, name) =>
  page.screenshot({ path: path.join(output, name), animations: "disabled" });
async function login(page, username) {
  await page.goto(`${base}/#/login`);
  await page.getByRole("textbox", { name: "用户名 / 邮箱" }).fill(username);
  await page
    .getByRole("textbox", { name: "密码", exact: true })
    .fill("navigation-demo");
  await page.getByRole("button", { name: "登录", exact: true }).click();
  await page.waitForURL("**/#/welcome");
  await page.getByRole("navigation", { name: "一级导航" }).waitFor();
  await page.locator(".el-message").waitFor({ state: "hidden" });
  await page.evaluate(() => document.fonts.ready);
}
async function geometry(page) {
  return page.locator(".studyflow-navigation").evaluate((nav) => ({
    bounds: nav.getBoundingClientRect().toJSON(),
    background: getComputedStyle(nav).backgroundColor,
    items: [...nav.querySelectorAll(".el-menu-item")].map((item) => ({
      title: item.getAttribute("aria-label"),
      bounds: item.getBoundingClientRect().toJSON(),
      radius: getComputedStyle(item).borderRadius,
    })),
    images: [...nav.querySelectorAll("img")].map((img) => ({
      loaded: img.complete && img.naturalWidth > 0,
      bounds: img.getBoundingClientRect().toJSON(),
    })),
    overflow: document.documentElement.scrollWidth > innerWidth,
  }));
}
(async () => {
  const browser = await chromium.launch({ channel: "chrome", headless: true });
  try {
    report.browser = browser.version();
    for (const [username, label] of [
      ["common", "普通学习者"],
      ["leader", "小组组长"],
      ["admin", "系统管理员"],
    ]) {
      const context = await browser.newContext({
        viewport: report.viewport,
        deviceScaleFactor: 1,
      });
      const page = await context.newPage();
      page.on("pageerror", (e) => report.errors.push(e.message));
      page.on("response", (response) => {
        if (response.status() >= 400)
          report.errors.push(
            `${response.status()} ${response.url().split("?")[0]}`,
          );
      });
      await login(page, username);
      const nav = page.getByRole("navigation", { name: "一级导航" });
      const admin = nav.getByRole("menuitem", {
        name: "管理后台",
        exact: true,
      });
      assert.equal(await admin.count(), username === "admin" ? 1 : 0);
      const measured = await geometry(page);
      assert.equal(measured.bounds.width, 48);
      assert.equal(measured.bounds.height, 784);
      assert.equal(measured.background, "rgb(35, 114, 247)");
      assert.equal(measured.overflow, false);
      for (const item of measured.items) {
        assert.equal(item.bounds.x, 7);
        assert.equal(item.bounds.width, 34);
        assert.equal(item.bounds.height, 34);
        assert.equal(item.radius, "7px");
      }
      for (const [i, img] of measured.images.entries()) {
        assert.ok(img.loaded);
        assert.equal(img.bounds.width, i === 0 ? 34 : 21);
        assert.equal(img.bounds.height, i === 0 ? 34 : 21);
        assert.equal(img.bounds.x, i === 0 ? 7 : 13.5);
      }
      report.roles[username] = { label, geometry: measured };
      await page.mouse.move(500, 500);
      await screenshot(page, `navigation-${username}-1440x784.png`);
      check(`${username}: Mock 登录、菜单权限及 Figma 尺寸`);
      for (const [title, route] of [
        ["学习日历", "calendar"],
        ["小组协作", "groups"],
        ["个人统计", "statistics"],
        ["搜索", "search"],
        ["系统公告", "announcements"],
        ...(username === "admin" ? [["管理后台", "admin"]] : []),
      ]) {
        await nav.getByRole("menuitem", { name: title, exact: true }).click();
        await page.waitForURL(`**/#/${route}`);
        assert.equal(await nav.locator('[aria-current="page"]').count(), 1);
        assert.equal(
          await nav.locator('[aria-current="page"]').getAttribute("aria-label"),
          title,
        );
        await page.waitForFunction(() => {
          const n = document.querySelector(
            '.studyflow-navigation [aria-current="page"]',
          );
          return (
            n && getComputedStyle(n).backgroundColor === "rgb(255, 255, 255)"
          );
        });
        await page.waitForFunction(() =>
          [...document.querySelectorAll(".studyflow-navigation img")].every(
            (i) => i.complete && i.naturalWidth > 0,
          ),
        );
        const images = await nav
          .locator("img")
          .evaluateAll((imgs) =>
            imgs.every((i) => i.complete && i.naturalWidth > 0),
          );
        assert.ok(images);
      }
      check(`${username}: 全部菜单点击、路由及选中状态`);
      if (username === "admin")
        await screenshot(page, "navigation-admin-active-1440x784.png");
      await nav
        .getByRole("menuitem", { name: "学习任务", exact: true })
        .click();
      await page.waitForURL("**/#/welcome");
      await nav.getByRole("button", { name: "用户菜单" }).click();
      await page.getByText(label, { exact: true }).waitFor();
      if (username === "common")
        await screenshot(page, "navigation-account-1440x784.png");
      await page
        .getByRole("menuitem", { name: "个人资料", exact: true })
        .click();
      await page.waitForURL("**/#/profile");
      await nav.getByRole("button", { name: "用户菜单" }).click();
      await page
        .getByRole("menuitem", { name: "个人设置", exact: true })
        .click();
      await page.waitForURL("**/#/settings");
      check(`${username}: 头像身份、个人资料和设置入口`);
      if (username === "common") {
        await nav
          .getByRole("menuitem", { name: "学习任务", exact: true })
          .click();
        const calendar = nav.getByRole("menuitem", {
          name: "学习日历",
          exact: true,
        });
        await calendar.hover();
        await page
          .getByRole("tooltip", { name: "学习日历", exact: true })
          .waitFor();
        assert.equal(
          await calendar.evaluate((n) => getComputedStyle(n).backgroundColor),
          "rgba(255, 255, 255, 0.12)",
        );
        await screenshot(page, "navigation-hover-1440x784.png");
        await page.mouse.move(500, 500);
        await calendar.focus();
        await page.keyboard.press("Enter");
        await page.waitForURL("**/#/calendar");
        await nav.getByRole("menuitem", { name: "搜索", exact: true }).focus();
        await page.keyboard.press("Space");
        await page.waitForURL("**/#/search");
        await page.goBack();
        await page.waitForURL("**/#/calendar");
        assert.equal(
          await nav.locator('[aria-current="page"]').getAttribute("aria-label"),
          "学习日历",
        );
        await page.goForward();
        await page.waitForURL("**/#/search");
        await Promise.all([
          page.waitForEvent("load"),
          nav.getByRole("button", { name: "刷新", exact: true }).click(),
        ]);
        await nav.waitFor();
        assert.ok(page.url().endsWith("/#/search"));
        assert.equal(
          await nav.locator('[aria-current="page"]').getAttribute("aria-label"),
          "搜索",
        );
        check("Tooltip、Hover、Enter/Space、前进后退、刷新保留登录和选中状态");
        for (const viewport of [
          { width: 1024, height: 768 },
          { width: 1280, height: 720 },
          { width: 1920, height: 1080 },
        ]) {
          await page.setViewportSize(viewport);
          const g = await geometry(page);
          assert.equal(g.bounds.width, 48);
          assert.equal(g.bounds.height, viewport.height);
          assert.equal(g.overflow, false);
          const last = g.items.at(-1);
          assert.equal(last.bounds.y, viewport.height - 71);
        }
        await page.setViewportSize(report.viewport);
        check("1024×768、1280×720、1920×1080：48px 导航、底部锚定、无横向溢出");
      }
      if (username !== "admin") {
        await page.goto(`${base}/#/admin`);
        await page.waitForURL("**/#/access-denied");
        assert.equal(await page.locator(".studyflow-navigation").count(), 0);
        await page.reload();
        await page.waitForURL("**/#/access-denied");
        await page
          .getByRole("button", { name: "返回首页", exact: true })
          .click();
        await page.waitForURL("**/#/welcome");
        await nav.waitFor();
        check(`${username}: 直接访问管理后台及刷新均拒绝`);
      } else {
        await page.goto(`${base}/#/admin`);
        await nav.waitFor();
        await page.reload();
        await nav.waitFor();
        assert.equal(
          await nav.locator('[aria-current="page"]').getAttribute("aria-label"),
          "管理后台",
        );
        check("admin: 管理路由直接访问和刷新");
      }
      await nav.getByRole("button", { name: "用户菜单" }).click();
      await page
        .getByRole("menuitem", { name: "退出登录", exact: true })
        .click();
      await page.waitForURL("**/#/login");
      await page.goto(`${base}/#/admin`);
      await page.waitForURL("**/#/login");
      check(`${username}: 原 Store 退出、未登录访问拦截`);
      await context.close();
    }
    assert.deepEqual(report.errors, []);
    const { default: pixelmatch } = await import(require.resolve("pixelmatch"));
    const reference = PNG.sync.read(
      fs.readFileSync(path.join(output, "figma-reference.png")),
    );
    const actual = PNG.sync.read(
      fs.readFileSync(path.join(output, "navigation-common-1440x784.png")),
    );
    const refCrop = new PNG({ width: 48, height: 784 }),
      actualCrop = new PNG({ width: 48, height: 784 }),
      diff = new PNG({ width: 48, height: 784 });
    PNG.bitblt(reference, refCrop, 0, 0, 48, 784, 0, 0);
    PNG.bitblt(actual, actualCrop, 0, 0, 48, 784, 0, 0);
    const pixels = pixelmatch(
      refCrop.data,
      actualCrop.data,
      diff.data,
      48,
      784,
      { threshold: 0.1 },
    );
    const comparison = new PNG({ width: 160, height: 784, fill: true });
    comparison.data.fill(255);
    PNG.bitblt(refCrop, comparison, 0, 0, 48, 784, 0, 0);
    PNG.bitblt(actualCrop, comparison, 0, 0, 48, 784, 56, 0);
    PNG.bitblt(diff, comparison, 0, 0, 48, 784, 112, 0);
    fs.writeFileSync(
      path.join(output, "navigation-comparison.png"),
      PNG.sync.write(comparison),
    );
    report.visual = {
      scope: "左侧 48×784 CSS px；不比较未开发的右侧内容",
      threshold: 0.1,
      pixels,
      total: 48 * 784,
      ratio: pixels / (48 * 784),
    };
    fs.writeFileSync(
      path.join(output, "verification.json"),
      JSON.stringify(report, null, 2) + "\n",
    );
    console.log(
      JSON.stringify(
        {
          checks: report.checks,
          visual: report.visual,
          browser: report.browser,
          errors: report.errors,
        },
        null,
        2,
      ),
    );
  } finally {
    await browser.close();
  }
})().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
