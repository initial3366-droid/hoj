import ajax, { get, post, put, remove } from './http'

export default {
  // Group Problem
  getGroupProblemList: get("group/get-problem-list", (currentPage, limit, gid) => ({ currentPage, limit, gid })),

  getGroupAdminProblemList: get("group/get-admin-problem-list",
    (currentPage, limit, gid) => ({ currentPage, limit, gid })),

  getGroupProblem: get("group/problem", (pid) => ({ pid })),

  addGroupProblem: post("group/problem"),

  updateGroupProblem: put("group/problem"),

  deleteGroupProblem: remove("group/problem", (pid) => ({ pid })),

  getGroupProblemCases: get("group/get-problem-cases", (pid, isUpload) => ({ pid, isUpload })),
  getGroupProblemTags: get("get-problem-tags", (pid) => ({ pid })),

  getGroupProblemTagList: get("group/get-all-problem-tags", (gid) => ({ gid })),

  groupCompileSpj(data, gid) {
    return ajax("/api/group/compile-spj", 'post', {
      data: data,
      params: { gid }
    })
  },

  groupCompileInteractive(data, gid) {
    return ajax("/api/group/compile-interactive", 'post', {
      data: data,
      params: { gid }
    })
  },

  changeGroupProblemAuth(pid, auth) {
    return ajax("/api/group/change-problem-auth", 'put', {
      params: { pid, auth }
    })
  },
}
