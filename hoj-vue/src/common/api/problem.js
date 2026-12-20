import ajax, { get } from './http'

export default {
  // Problem List页的相关请求
  getProblemTagList: get("get-all-problem-tags", (oj) => ({ oj })),

  getProblemTagsAndClassification: get("get-problem-tags-and-classification", (oj) => ({ oj })),

  getHeuristicScores: get('heuristic/scores'),

  getProblemList(searchParams) {
    let params = {}
    Object.keys(searchParams).forEach((element) => {
      if (searchParams[element] !== '' && searchParams[element] !== null && searchParams[element] !== undefined) {
        params[element] = searchParams[element]
      }
    })
    return ajax('/api/get-problem-list', 'get', {
      params: params
    })
  },

  // 查询当前登录用户对题目的提交状态
  getUserProblemStatus(pidList, isContestProblemList, cid, gid, containsEnd = false) {
    return ajax("/api/get-user-problem-status", 'post', {
      data: {
        pidList,
        isContestProblemList,
        cid,
        gid,
        containsEnd
      }
    })
  },
  // 随机来一题
  pickone: get("get-random-problem", () => undefined),

  // Problem详情页的相关请求
  getProblem: get("get-problem-detail", (problemId, cid, gid) => ({ problemId, gid })),

  // 获取题目代码模板
  getProblemCodeTemplate: get("get-problem-code-template", (pid) => ({ pid })),
}
