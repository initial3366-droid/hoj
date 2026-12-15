import ajax, { get, post, put, remove } from './http'
import utils from '@/common/utils'

export default {
  admin_getTrainingList(currentPage, limit, keyword) {
    let params = { currentPage, limit }
    if (keyword) {
      params.keyword = keyword
    }
    return ajax('/api/admin/training/get-training-list', 'get', {
      params: params
    })
  },
  admin_changeTrainingStatus(tid, status, author) {
    return ajax('/api/admin/training/change-training-status', 'put', {
      params: {
        tid,
        status,
        author
      }
    })
  },

  admin_getTrainingProblemList(params) {
    params = utils.filterEmptyValue(params)
    return ajax('/api/admin/training/get-problem-list', 'get', {
      params
    })
  },

  admin_deleteTrainingProblem: remove("admin/training/problem", (pid, tid) => ({ pid, tid })),

  admin_addTrainingProblemFromPublic: post("admin/training/add-problem-from-public"),

  admin_addTrainingRemoteOJProblem: get("admin/training/import-remote-oj-problem",
    (name, problemId, tid) => ({ name, problemId, tid })),

  admin_updateTrainingProblem: put("admin/training/problem"),

  admin_createTraining: post("admin/training"),
  admin_getTraining: get("admin/training", (tid) => ({ tid })),
  admin_editTraining: put("admin/training"),
  admin_deleteTraining: remove("admin/training", (tid) => ({ tid })),

  admin_addCategory: post("admin/training/category"),

  admin_updateCategory: put("admin/training/category"),

  admin_deleteCategory: remove("admin/training/category", (cid) => ({ cid })),
}
