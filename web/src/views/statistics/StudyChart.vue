<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, watch } from "vue";
import echarts from "@/plugins/echarts";
import type { EChartsCoreOption } from "echarts/core";
const props = defineProps<{ option: EChartsCoreOption }>();
const root = ref<HTMLDivElement>();
let chart: ReturnType<typeof echarts.init> | undefined;
const observer = new ResizeObserver(() => chart?.resize());
function render() {
  chart?.setOption(props.option, true);
}
onMounted(() => {
  chart = echarts.init(root.value!);
  render();
  observer.observe(root.value!);
});
watch(() => props.option, render);
onBeforeUnmount(() => {
  observer.disconnect();
  chart?.dispose();
  chart = undefined;
});
</script>
<template><div ref="root" role="img" /></template>
