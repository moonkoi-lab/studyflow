import type { FormRules } from "element-plus";
import { taken } from "@/mocks/registration";
export const accountRules: FormRules = {
  username: [
    { required: true, whitespace: true, message: "请输入用户名" },
    { validator: (_, v) => !taken(v), message: "用户名已存在", trigger: "blur" }
  ],
  email: { required: true, type: "email", message: "请输入有效的邮箱地址" },
  password: [
    { required: true, whitespace: true, message: "请输入密码" },
    { min: 8, message: "密码至少 8 位" }
  ]
};
