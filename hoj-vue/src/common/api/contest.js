import ajax, { get, post, put } from './http'

export default {
  // 比赛列表页的请求
  getContestList(currentPage, limit, query) {
    let params = {
      currentPage,
      limit
    }
    if (query !== undefined) {
      Object.keys(query).forEach((element) => {
        if (query[element] !== null && query[element] !== '' && query[element] !== undefined) {
          params[element] = query[element]
        }
      })
    }
    return ajax('/api/get-contest-list', 'get', {
      params: params
    })
  },

  // 比赛详情的请求
  getContest: get("get-contest-info", (cid) => ({ cid })),
  // 获取赛外榜单比赛的信息
  getScoreBoardContestInfo: get("get-contest-outsize-info", (cid) => ({ cid })),
  // 提供比赛外榜排名数据
  getContestOutsideScoreboard: post("get-contest-outside-scoreboard"),
  // 注册私有比赛权限
  registerContest: post("register-contest", (cid, password) => ({ cid, password })),
  // 获取注册比赛权限
  getContestAccess: get("get-contest-access", (cid) => ({ cid })),
  // 获取比赛题目列表
  getContestProblemList(cid, containsEnd = false) {
    return ajax('/api/get-contest-problem', 'get', {
      params: { cid, containsEnd }
    })
  },
  // 获取比赛题目详情
  getContestProblem(displayId, cid, gid, containsEnd = false) {
    return ajax('/api/get-contest-problem-details', 'get', {
      params: { displayId, cid, containsEnd}
    })
  },
  // 获取比赛提交列表
  getContestSubmissionList(limit, params) {
    params.limit = limit
    return ajax('/api/contest-submissions', 'get', {
      params
    })
  },

  getContestRank: post("get-contest-rank"),

  // 获取比赛公告列表
  getContestAnnouncementList: get("get-contest-announcement",
    (currentPage, limit, cid) => ({ currentPage, limit, cid })),

  // 获取比赛未阅读公告列表
  getContestUserNotReadAnnouncement: post("get-contest-not-read-announcement"),

  // 获取acm比赛ac信息
  getACMACInfo: get("get-contest-ac-info"),
  // 确认ac信息
  updateACInfoCheckedStatus: put("check-contest-ac-info"),

  // 提交打印文本
  submitPrintText: post("submit-print-text"),

  // 获取比赛打印文本列表
  getContestPrintList: get("get-contest-print"),

  // 更新比赛打印的状态
  updateContestPrintStatus(params) {
    return ajax('/api/check-contest-print-status', 'put', {
      params
    })
  },

  // 比赛题目对应的提交重判
  ContestRejudgeProblem: get("admin/judge/rejudge-contest-problem"),
}
