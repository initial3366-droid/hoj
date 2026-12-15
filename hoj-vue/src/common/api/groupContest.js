import ajax, { get, post, put, remove } from './http'

export default {
  //Group Contest
  getGroupContestList: get("group/get-contest-list", (currentPage, limit, gid) => ({ currentPage, limit, gid })),

  getGroupAdminContestList: get("group/get-admin-contest-list",
    (currentPage, limit, gid) => ({ currentPage, limit, gid })),

  getGroupContest: get("group/contest", (cid) => ({ cid })),

  addGroupContest: post("group/contest"),

  updateGroupContest: put("group/contest"),

  deleteGroupContest: remove("group/contest", (cid) => ({ cid })),

  changeGroupContestVisible(cid, visible) {
    return ajax("/api/group/change-contest-visible", 'put', {
      params: { cid, visible }
    })
  },

  getGroupContestProblemList(currentPage, limit, query) {
    let params = { currentPage, limit }
    Object.keys(query).forEach((element) => {
      if (query[element] !== '' && query[element] !== null && query[element] !== undefined) {
        params[element] = query[element]
      }
    })
    return ajax("/api/group/get-contest-problem-list", 'get', {
      params: params
    })
  },

  addGroupContestProblem: post("group/contest-problem"),

  getGroupContestProblem: get("group/contest-problem", (pid, cid) => ({ pid, cid })),

  updateGroupContestProblem: put("group/contest-problem"),

  applyGroupProblemPublic(pid, isApplied) {
    return ajax("/api/group/apply-public", 'put', {
      params: { pid, isApplied }
    })
  },

  deleteGroupContestProblem: remove("group/contest-problem", (pid, cid) => ({ pid, cid })),

  addGroupContestProblemFromPublic: post("group/add-contest-problem-from-public"),

  addGroupContestProblemFromGroup(problemId, cid, displayId) {
    return ajax("/api/group/add-contest-problem-from-group", 'post', {
      params: { problemId, cid, displayId }
    })
  },

  getGroupContestAnnouncementList: get("group/get-contest-announcement-list",
    (currentPage, limit, cid) => ({ currentPage, limit, cid })),

  addGroupContestAnnouncement: post("group/contest-announcement"),

  updateGroupContestAnnouncement: put("group/contest-announcement"),

  deleteGroupContestAnnouncement: remove("group/contest-announcement", (aid, cid) => ({ aid, cid })),
}
