import { get, post } from './http'

export default {
  // ACM赛制或OI赛制的排行榜
  getUserRank: get("get-rank-list",
    (currentPage, limit, type, searchUser) => ({ currentPage, limit, type, searchUser })),

  // about页部分请求
  getAllLanguages: get("languages", (all) => ({ all })),
  // userhome页的请求
  getUserInfo: get("get-user-home-info", (uid, username) => ({ uid, username })),

  getUserCalendarHeatmap: get("get-user-calendar-heatmap", (uid, username) => ({ uid, username })),

  // setting页的请求
  changePassword: post("change-password"),
  getChangeEmailCode: get("get-change-email-code", (email) => ({ email })),
  changeEmail: post("change-email"),
  changeUserInfo: post("change-userInfo"),
}
