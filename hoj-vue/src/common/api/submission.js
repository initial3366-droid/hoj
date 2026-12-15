import ajax, { get, post, put } from './http'

export default {
  // 提交评测模块
  submitCode: post("submit-problem-judge"),
  // 获取单个提交的信息
  getSubmission: get("get-submission-detail", (submitId) => ({ submitId })),
  // 在线调试
  submitTestJudge: post("submit-problem-test-judge"),
  // 获取调试结果
  getTestJudgeResult: get("get-test-judge-result", (testJudgeKey) => ({ testJudgeKey })),
  // 获取最近一次通过的代码
  getUserLastAccepetedCode(pid, cid){
    let params = {
      pid
    }
    if(cid){
      params.cid = cid
    }
    return ajax('/api/get-last-ac-code', 'get', {
      params: params
    })
  },
  // 获取题目专注模式底部题目列表
  getFullScreenProblemList: get("get-full-screen-problem-list", (tid, cid) => ({ tid, cid })),
  // 获取单个提交的全部测试点详情
  getAllCaseResult: get("get-all-case-result", (submitId) => ({ submitId })),
  // 远程虚拟判题失败进行重新提交
  reSubmitRemoteJudge: get("resubmit", (submitId) => ({ submitId })),
  // 更新提交详情
  updateSubmission: put("submission"),
  getSubmissionList(limit, params) {
    params.limit = limit
    return ajax('/api/get-submission-list', 'get', {
      params
    })
  },
  checkSubmissonsStatus: post("check-submissions-status", (submitIds, cid) => ({ submitIds, cid })),
  checkContestSubmissonsStatus: post("check-contest-submissions-status", (submitIds, cid) => ({ submitIds, cid })),

  submissionRejudge: get("admin/judge/rejudge", (submitId) => ({ submitId })),

  admin_manualJudge: get("admin/judge/manual-judge", (submitId, status, score) => ({ submitId, status, score })),

  admin_cancelJudge: get("admin/judge/cancel-judge", (submitId) => ({ submitId })),
}
