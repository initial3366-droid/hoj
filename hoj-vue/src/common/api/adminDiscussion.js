import ajax, { get, put } from './http'

export default {
  admin_updateDiscussion: put("admin/discussion"),

  admin_deleteDiscussion(data) {
    return ajax("/api/admin/discussion", 'delete', {
      data
    })
  },
  admin_getDiscussionReport: get("admin/discussion-report", (currentPage, limit) => ({ currentPage, limit })),
  admin_updateDiscussionReport: put("admin/discussion-report")
}
