import ajax, { get, post, put, remove } from './http'
import utils from '@/common/utils'

export default {
  getLanguages: get("languages", (pid, all) => ({ pid, all })),
  getProblemLanguages: get("get-problem-languages", (pid) => ({ pid: pid })),

  admin_getProblemList(params) {
    params = utils.filterEmptyValue(params)
    return ajax('/api/admin/problem/get-problem-list', 'get', {
      params
    })
  },

  admin_addRemoteOJProblem: get("admin/problem/import-remote-oj-problem", (name, problemId) => ({ name, problemId })),

  admin_addContestRemoteOJProblem: get("admin/contest/import-remote-oj-problem",
    (name, problemId, cid, displayId) => ({ name, problemId, cid, displayId })),

  admin_createProblem: post("admin/problem"),
  admin_editProblem: put("admin/problem"),
  admin_deleteProblem: remove("admin/problem", (pid) => ({ pid })),
  admin_changeProblemAuth: put("admin/problem/change-problem-auth"),
  admin_getProblem: get("admin/problem", (pid) => ({ pid })),
  admin_getAllProblemTagList: get("get-all-problem-tags", (oj) => ({ oj })),

  admin_getProblemTags: get("get-problem-tags", (pid) => ({ pid })),
  admin_getProblemCases: get("admin/problem/get-problem-cases", (pid, isUpload) => ({ pid, isUpload })),
  compileSPJ: post("admin/problem/compile-spj"),
  compileInteractive: post("admin/problem/compile-interactive"),

  admin_addTag: post("admin/tag"),

  admin_updateTag: put("admin/tag"),

  admin_deleteTag: remove("admin/tag", (tid) => ({ tid })),

  admin_getTagClassification: get("admin/tag/classification", (oj) => ({ oj })),

  admin_addTagClassification: post("admin/tag/classification"),

  admin_updateTagClassification: put("admin/tag/classification"),

  admin_deleteTagClassification: remove("admin/tag/classification", (tcid) => ({ tcid })),

  admin_getGroupApplyProblemList(params) {
    params = utils.filterEmptyValue(params)
    return ajax('/api/admin/group-problem/list', 'get', {
      params
    })
  },

  admin_changeGroupProblemApplyProgress: put("admin/group-problem/change-progress"),
}
