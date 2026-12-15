import { get, post, put, remove } from './http'

export default {
  // Group Discussion
  getGroupDiscussionList: get("group/get-discussion-list",
    (currentPage, limit, gid, pid) => ({ currentPage, limit, gid, pid })),

  getGroupAdminDiscussionList: get("group/get-admin-discussion-list",
    (currentPage, limit, gid) => ({ currentPage, limit, gid })),

  addGroupDiscussion: post("group/discussion"),

  updateGroupDiscussion: put("group/discussion"),

  deleteGroupDiscussion: remove("group/discussion", (did) => ({ did })),

  getGroupRank: get("get-group-rank-list",
    (currentPage, limit, gid, type, searchUser) => ({ currentPage, limit, gid, type, searchUser })),
}
