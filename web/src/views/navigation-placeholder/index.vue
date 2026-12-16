<script setup lang="ts">
import { useRoute } from "vue-router";
const route = useRoute();
</script>

<template>
  <section
    class="navigation-placeholder"
    aria-labelledby="navigation-page-title"
  >
    <h1 id="navigation-page-title">{{ route.meta.title }}</h1>
    <p>页面待开发</p>
  </section>
</template>

<style scoped lang="scss">
.navigation-placeholder {
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: center;
  justify-content: center;
  min-height: 100%;
  padding: 24px;
  color: #9298a5;

  h1 {
    font-size: 18px;
    font-weight: 500;
    color: #646c7a;
  }

  p {
    font-size: 14px;
  }
}
</style>
