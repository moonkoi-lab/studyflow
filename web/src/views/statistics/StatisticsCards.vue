<script setup lang="ts">
defineProps<{ cards: (string | number)[][] }>();
</script>
<template>
  <div class="cards">
    <article v-for="[name, value, hint] in cards" :key="name">
      <span>{{ name }}</span
      ><strong>{{ value }}</strong
      ><small>{{ hint }}</small>
    </article>
  </div>
</template>
<style scoped lang="scss">
article {
  min-width: 0;
  padding: 18px;
  background: #f5f6fb;
  border-radius: 8px;
}

.cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;

  article {
    display: flex;
    flex-direction: column;
    gap: 7px;
    height: 106px;
    padding: 14px;
    font-size: 12px;
    line-height: 16px;
    color: #858c99;
  }

  strong {
    font-size: 25px;
    line-height: 30px;
    color: #202329;
  }

  small {
    font-size: 11px;
  }
}

@media (width<980px) {
  .cards {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
