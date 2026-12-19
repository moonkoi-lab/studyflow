<script setup lang="ts">
import cap from "@/assets/login/studyflow/graduation-cap.svg?url";
import separator from "@/assets/login/studyflow/separator.svg?url";
import wordmark from "@/assets/login/studyflow/wordmark.svg?url";
</script>
<template>
  <div class="login-logo" role="img" aria-label="学序 StudyFlow">
    <img class="logo-cap" :src="cap" alt="" />
    <img class="logo-separator" :src="separator" alt="" />
    <img class="logo-wordmark" :src="wordmark" alt="" />
  </div>
</template>
<style lang="scss" scoped>
@import url("@/style/login.scss");
</style>
