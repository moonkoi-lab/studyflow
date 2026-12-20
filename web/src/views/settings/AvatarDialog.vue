<script setup lang="ts">
import { ref, onBeforeUnmount } from "vue";
import { ElMessage, type UploadFile, type UploadInstance } from "element-plus";
import Plus from "~icons/lucide/image-plus";
import TaskDialog from "../welcome/TaskDialog.vue";
import { useUserStore } from "@/store/modules/user";
const emit = defineEmits<{ close: [] }>();
const user = useUserStore(),
  id = user.businessId;
const preview = ref(""),
  name = ref(""),
  loading = ref(false),
  upload = ref<UploadInstance>();
let seq = 0;
onBeforeUnmount(() => {
  seq++;
});
async function select(file: UploadFile) {
  const current = ++seq;
  upload.value?.clearFiles();
  preview.value = name.value = "";
  loading.value = true;
  try {
    const raw = file.raw;
    if (
      !raw ||
      !/^image\/(png|jpeg)$/.test(raw.type) ||
      !/[.](png|jpe?g)$/i.test(raw.name)
    )
      throw Error();
    const bytes = new Uint8Array(await raw.slice(0, 8).arrayBuffer());
    const signature =
      raw.type === "image/png"
        ? [137, 80, 78, 71, 13, 10, 26, 10]
        : [255, 216, 255];
    if (!signature.every((n, i) => bytes[i] === n)) throw Error();
    const src = await new Promise<string>((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => resolve(String(reader.result));
      reader.onerror = reader.onabort = reject;
      reader.readAsDataURL(raw);
    });
    const img = new Image();
    img.src = src;
    await img.decode();
    if (current === seq) {
      preview.value = src;
      name.value = raw.name;
    }
  } catch {
    if (current === seq) ElMessage.error("请选择有效的 JPG 或 PNG 图片");
  } finally {
    if (current === seq) loading.value = false;
  }
}
async function save() {
  if (!preview.value || !user.updateProfile(id, { avatar: preview.value }))
    return false;
  ElMessage.success("头像已更新");
  return true;
}
</script>
<template>
  <TaskDialog
    class="avatar-dialog"
    title="更换头像"
    confirm-text="保存头像"
    :disabled="!preview || loading"
    :submit="save"
    @close="emit('close')"
  >
    <div class="avatar-grid">
      <el-upload
        ref="upload"
        accept="image/png,image/jpeg"
        :auto-upload="false"
        :show-file-list="false"
        :on-change="select"
        :class="{ chosen: preview }"
      >
        <Plus /><strong>{{ name || "点击选择图片" }}</strong
        ><span>支持 JPG、PNG 格式</span
        ><el-button :loading="loading">{{
          preview ? "重新选择" : "选择图片"
        }}</el-button>
      </el-upload>
      <div>
        <el-avatar :size="96" :src="preview || user.profile.avatar" />
        <p>{{ preview ? "新头像预览" : "当前头像" }}</p>
      </div>
    </div>
    <p>
      {{
        preview
          ? "确认预览效果后保存，头像将同步更新。"
          : "选择本地图片后预览，确认后才会更新头像。"
      }}
    </p>
  </TaskDialog>
</template>
<style lang="scss">
.avatar-dialog.el-dialog {
  --field-gap: 16px;
  --el-color-primary: #2372f7;

  min-height: 356px;

  p,
  .avatar-grid {
    font-size: 12px;
    line-height: 16px;
    color: #858c99;
  }

  .avatar-grid {
    display: grid;
    grid-template-columns: 59% 1fr;
    align-items: center;
    margin-bottom: 16px;
    text-align: center;
  }

  .el-upload {
    display: flex;
    flex-direction: column;
    gap: 9px;
    justify-content: center;
    width: 100%;
    height: 158px;
    background: #f8f9fc;
    border: 1px dashed #cbd8f3;
    border-radius: 8px;

    svg {
      width: 26px;
      height: 26px;
      color: #2372f7;
    }

    svg * {
      stroke-width: 1.75;
    }

    strong {
      max-width: 90%;
      overflow: hidden;
      text-overflow: ellipsis;
      font-size: 14px;
      color: #2372f7;
      white-space: nowrap;
    }

    .el-button {
      width: 100px;
      height: 32px;
      font-size: 12px;
      font-weight: 700;
      color: #2372f7;
    }
  }

  .chosen .el-upload {
    border-color: #2372f7;

    strong {
      color: #202329;
    }
  }

  .el-avatar {
    margin-bottom: 8px;
  }
}
</style>
