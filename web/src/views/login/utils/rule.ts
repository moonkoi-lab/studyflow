import type { FormRules } from "element-plus";

/** 登录只检查必填项；密码强度属于注册流程，认证交由原登录接口处理。 */
export const loginRules: FormRules = {
  username: [
    {
      required: true,
      whitespace: true,
      message: "请输入用户名或邮箱",
      trigger: "blur"
    }
  ],
  password: [{ required: true, message: "请输入密码", trigger: "blur" }]
};
