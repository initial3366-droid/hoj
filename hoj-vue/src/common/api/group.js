import ajax, { get, post, put, remove } from './http'

export default {
  // Group
  getGroupList(currentPage, limit, query) {
    let params = { currentPage, limit }
    Object.keys(query).forEach((element) => {
      if (query[element] !== '' && query[element] !== null && query[element] !== undefined) {
        params[element] = query[element]
      }
    })
    return ajax('/api/get-group-list', 'get', {
      params: params
    })
  },

  getGroup: get("get-group-detail", (gid) => ({ gid })),

  addGroup: post("group"),

  updateGroup: put("group"),

  deleteGroup: remove("group", (gid) => ({ gid })),

  getGroupAccess: get("get-group-access", (gid) => ({ gid })),

  getGroupAuth: get("get-group-auth", (gid) => ({ gid })),

  // Group Member
  getGroupMemberList: get("group/get-member-list", (currentPage, limit, gid) => ({ currentPage, limit, gid })),

  getGroupApplyList: get("group/get-apply-list", (currentPage, limit, gid) => ({ currentPage, limit, gid })),

  addGroupMember(gid, code, reason) {
    return ajax("/api/group/member", 'post', {
      params: { gid, code, reason }
    })
  },

  updateGroupMember: put("group/member"),

  deleteGroupMember: remove("group/member", (uid, gid) => ({ uid, gid })),

  exitGroup: remove("group/member/exit", (gid) => ({ gid })),

  // Group Announcement
  getGroupAnnouncementList: get("group/get-announcement-list",
    (currentPage, limit, gid) => ({ currentPage, limit, gid })),

  getGroupAdminAnnouncementList: get("group/get-admin-announcement-list",
    (currentPage, limit, gid) => ({ currentPage, limit, gid })),

  addGroupAnnouncement: post("group/announcement"),

  updateGroupAnnouncement: put("group/announcement"),

  deleteGroupAnnouncement: remove("group/announcement", (aid) => ({ aid })),
}
