import ajax, { get, post, put, remove } from './http'
import utils from '@/common/utils'

export default {
  admin_getContestProblemInfo: get("admin/contest/contest-problem", (pid, cid) => ({ cid, pid })),
  admin_setContestProblemInfo: put("admin/contest/contest-problem"),

  admin_getContestProblemList(params) {
    params = utils.filterEmptyValue(params)
    return ajax('/api/admin/contest/get-problem-list', 'get', {
      params
    })
  },

  admin_getContestProblem: get("admin/contest/problem", (pid) => ({ pid })),
  admin_createContestProblem: post("admin/contest/problem"),
  admin_editContestProblem: put("admin/contest/problem"),
  admin_deleteContestProblem: remove("admin/contest/problem", (pid, cid) => ({ pid, cid })),
  admin_addContestProblemFromPublic: post("admin/contest/add-problem-from-public"),

  exportProblems(data) {
    return ajax('export_problem', 'post', {
      data
    })
  },

  admin_createContest: post("admin/contest"),
  admin_getContest: get("admin/contest", (cid) => ({ cid })),
  admin_editContest: put("admin/contest"),
  admin_deleteContest: remove("admin/contest", (cid) => ({ cid })),
  admin_changeContestVisible(cid, visible, uid) {
    return ajax('/api/admin/contest/change-contest-visible', 'put', {
      params: {
        cid,
        visible,
        uid
      }
    })
  },
  admin_getContestList(currentPage, limit, keyword) {
    let params = { currentPage, limit }
    if (keyword) {
      params.keyword = keyword
    }
    return ajax('/api/admin/contest/get-contest-list', 'get', {
      params: params
    })
  },
  admin_getContestAnnouncementList: get("admin/contest/announcement",
    (cid, currentPage, limit) => ({ cid, currentPage, limit })),
  admin_createContestAnnouncement: post("admin/contest/announcement"),
  admin_deleteContestAnnouncement: remove("admin/contest/announcement", (aid) => ({ aid })),
  admin_updateContestAnnouncement: put("admin/contest/announcement"),
}
