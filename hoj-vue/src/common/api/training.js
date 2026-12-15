import ajax, { get, post } from './http'

export default {
  // 获取训练分类列表
  getTrainingCategoryList: get("get-training-category", () => undefined),

  // 获取训练列表
  getTrainingList(currentPage, limit, query) {
    let params = {
      currentPage,
      limit
    }
    if (query !== undefined) {
      Object.keys(query).forEach((element) => {
        if (query[element]) {
          params[element] = query[element]
        }
      })
    }
    return ajax('/api/get-training-list', 'get', {
      params: params
    })
  },

  // 获取训练详情
  getTraining: get("get-training-detail", (tid) => ({ tid })),
  // 注册私有训练
  registerTraining: post("register-training", (tid, password) => ({ tid, password })),
  // 获取注册训练权限
  getTrainingAccess: get("get-training-access", (tid) => ({ tid })),
  // 获取训练题目列表
  getTrainingProblemList: get("get-training-problem-list", (tid) => ({ tid })),
  // 获取训练题目详情
  getTrainingProblem: get("get-training-problem-details", (displayId, cid) => ({ displayId, cid })),
  // 获取训练记录榜单
  getTrainingRank: get("get-training-rank"),
}
