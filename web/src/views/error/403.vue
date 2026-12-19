<script setup lang="ts">
import Brand from "../login/Brand.vue";
import denied from "@/assets/status/access-denied.png";
</script>
<template>
  <main class="denied">
    <header><Brand /></header>
    <section>
      <img :src="denied" width="168" height="168" alt="" />
      <h1>暂无访问权限</h1>
      <p>当前账号无权访问此页面，请联系管理员。</p>
      <el-button type="primary" @click="$router.replace('/')"
        >返回首页</el-button
      >
    </section>
  </main>
</template>
<style scoped lang="scss">
.denied {
  --el-color-primary: #2372f7;

  display: grid;
  grid-template-rows: 1fr auto 1fr;
  min-height: 100dvh;
  font-family: "Noto Sans SC", sans-serif;
  background: white;
}

header {
  padding: 30px;
}

section {
  display: flex;
  flex-direction: column;
  gap: 12px;
  align-items: center;
  min-height: 300px;
}

h1 {
  font-size: 18px;
  font-weight: 700;
  line-height: 22px;
  color: #20232a;
}

p {
  font-size: 14px;
  line-height: 17px;
  color: #7d8591;
}

.el-button {
  width: 120px;
  height: 36px;
  font-size: 12px;
  font-weight: 700;
}
</style>
