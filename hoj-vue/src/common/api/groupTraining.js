import ajax, { get, post, put, remove } from './http'

export default {
  // Group Training
  getGroupTrainingList: get("group/get-training-list", (currentPage, limit, gid) => ({ currentPage, limit, gid })),

  getGroupAdminTrainingList: get("group/get-admin-training-list",
    (currentPage, limit, gid) => ({ currentPage, limit, gid })),

  getGroupTraining: get("group/training", (tid) => ({ tid })),

  addGroupTraining: post("group/training"),

  updateGroupTraining: put("group/training"),

  deleteGroupTraining: remove("group/training", (tid) => ({ tid })),

  changeGroupTrainingStatus(tid, status) {
    return ajax("/api/group/change-training-status", 'put', {
      params: { tid, status }
    })
  },

  getGroupTrainingProblemList(currentPage, limit, query) {
    let params = { currentPage, limit }
    Object.keys(query).forEach((element) => {
      if (query[element] !== '' && query[element] !== null && query[element] !== undefined) {
        params[element] = query[element]
      }
    })
    return ajax("/api/group/get-training-problem-list", 'get', {
      params: params
    })
  },

  updateGroupTrainingProblem: put("group/training-problem"),

  deleteGroupTrainingProblem: remove("group/training-problem", (pid, tid) => ({ pid, tid })),

  addGroupTrainingProblemFromPublic: post("group/add-training-problem-from-public"),

  addGroupTrainingProblemFromGroup(problemId, tid) {
    return ajax("/api/group/add-training-problem-from-group", 'post', {
      params: { problemId, tid }
    })
  },
}
