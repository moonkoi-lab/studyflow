import type { FormRules } from "element-plus";

export const accountRules: FormRules = {
  username: [{ required: true, whitespace: true, message: "请输入用户名" }],
  email: { required: true, type: "email", message: "请输入有效的邮箱地址" },
  password: [
    { required: true, whitespace: true, message: "请输入密码" },
    { min: 8, message: "密码至少 8 位" }
  ]
};
