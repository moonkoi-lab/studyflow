<script setup lang="ts">
import UserAvatar from "@/components/UserAvatar.vue";
import { api, reportApi } from "@/api/modules";
import type { Profile } from "@/api/user";
import { ref, onBeforeUnmount } from "vue";
import { ElMessage, type UploadFile, type UploadInstance } from "element-plus";
import Plus from "~icons/lucide/image-plus";
import TaskDialog from "../welcome/TaskDialog.vue";
import { useUserStore } from "@/store/modules/user";
const emit = defineEmits<{ close: [] }>();
const user = useUserStore(),
  id = user.id;
const preview = ref(""),
  name = ref(""),
  loading = ref(false),
  upload = ref<UploadInstance>();
let selected: File | undefined;
let seq = 0;
onBeforeUnmount(() => {
  seq++;
});
async function select(file: UploadFile) {
  selected = undefined;
  const current = ++seq;
  upload.value?.clearFiles();
  preview.value = name.value = "";
  loading.value = true;
  try {
    const raw = file.raw;
    if (
      !raw ||
      raw.size > 5242880 ||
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
    if (Math.max(img.width, img.height) > 4096) throw Error();
    if (current === seq) {
      selected = raw;
      preview.value = src;
      name.value = raw.name;
    }
  } catch {
    if (current === seq)
      ElMessage.error("请选择 5 MiB 以内且单边不超过 4096 像素的 JPG 或 PNG");
  } finally {
    if (current === seq) loading.value = false;
  }
}
async function save() {
  if (!selected || user.id !== id) return false;
  const body = new FormData();
  body.append("file", selected);
  try {
    await user.applyProfile(
      await api<Profile>("me/avatar", "put", body, user.version)
    );
  } catch (error) {
    reportApi(error);
    return false;
  }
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
        <el-avatar v-if="preview" :size="96" :src="preview" /><UserAvatar
          v-else
          :size="96"
          :src="user.profile.avatar"
          >{{ user.profile.name[0] }}</UserAvatar
        >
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
