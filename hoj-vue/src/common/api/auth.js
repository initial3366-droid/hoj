import { get, post } from './http'

export default {
  // 用户账户的相关请求
  getRegisterEmail: get("get-register-code", (email) => ({ email: email })),

  login: post("login"),
  checkUsernameOrEmail: post("check-username-or-email", (username, email) => ({ username, email })),
  // 获取验证码
  getCaptcha: get("captcha", () => undefined),
  // 注册
  register: post("register"),
  logout: get("logout", () => undefined),

  // 账户的相关操作
  getUserAuthInfo: get("get-user-auth-info", () => undefined),

  // 账户的相关操作
  applyResetPassword: post("apply-reset-password"),
  resetPassword: post("reset-password"),
}
