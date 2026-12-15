import ajax, { get, post, put, remove } from './http'

export default {
  admin_getContestRoster: get("admin/contest/roster", (cid, currentPage, limit) => ({ cid, currentPage, limit })),
  admin_removeContestRegistration(cid, registrationId) {
    return ajax('/api/admin/contest/roster/' + registrationId, 'delete', { params: { cid } })
  },
  admin_importContestRoster: post("admin/contest/import-roster"),
  // 登录
  admin_login: post("admin/login", (username, password) => ({ username, password })),
  admin_logout: get("admin/logout", () => undefined),
  admin_getDashboardInfo: get("admin/dashboard/get-dashboard-info", () => undefined),
  getSessions: post("admin/dashboard/get-sessions"),
  //获取数据后台服务和nacos相关详情
  admin_getGeneralSystemInfo: get("admin/config/get-service-info", () => undefined),

  getJudgeServer: get("admin/config/get-judge-service-info", () => undefined),

  admin_getTeamAwards: get("admin/team-awards", (currentPage, limit) => ({ currentPage, limit })),
  admin_saveTeamAward(id, data) {
    const url = '/api/admin/team-awards'
    return id ? ajax(url + '/' + id, 'put', { data }) : ajax(url, 'post', { data })
  },
  admin_deleteTeamAward(id) {
    return ajax('/api/admin/team-awards/' + id, 'delete')
  },
  // 获取用户列表
  admin_getUserList(currentPage, limit, keyword, onlyAdmin) {
    let params = { currentPage, limit }
    if (keyword) {
      params.keyword = keyword
    }
    params.onlyAdmin = onlyAdmin
    return ajax('/api/admin/user/get-user-list', 'get', {
      params: params
    })
  },
  // 编辑用户
  admin_editUser: put("admin/user/edit-user"),
  admin_deleteUsers(ids) {
    return ajax('/api/admin/user/delete-user', 'delete', {
      data: { ids }
    })
  },
  admin_importUsers: post("admin/user/insert-batch-user", (users) => ({ users })),
  admin_generateUser: post("admin/user/generate-user"),
  // 获取公告列表
  admin_getAnnouncementList: get("admin/announcement", (currentPage, limit) => ({ currentPage, limit })),
  // 删除公告
  admin_deleteAnnouncement: remove("admin/announcement", (aid) => ({ aid })),
  // 修改公告
  admin_updateAnnouncement: put("admin/announcement"),
  // 添加公告
  admin_createAnnouncement: post("admin/announcement"),

  // 获取公告列表
  admin_getNoticeList: get("admin/msg/notice", (currentPage, limit, type) => ({ currentPage, limit, type })),
  // 删除公告
  admin_deleteNotice: remove("admin/msg/notice", (id) => ({ id })),
  // 修改公告
  admin_updateNotice: put("admin/msg/notice"),
  // 添加公告
  admin_createNotice: post("admin/msg/notice"),

  // 系统配置
  admin_getSMTPConfig: get("admin/config/get-email-config", () => undefined),
  admin_editSMTPConfig: put("admin/config/set-email-config"),

  admin_deleteHomeCarousel: remove("admin/config/home-carousel", (id) => ({ id })),

  admin_testSMTPConfig: post("admin/config/test-email", (email) => ({ email })),
  admin_getWebsiteConfig: get("admin/config/get-web-config", () => undefined),
  admin_editWebsiteConfig: put("admin/config/set-web-config"),
  admin_getDataBaseConfig: get("admin/config/get-db-and-redis-config", () => undefined),
  admin_editDataBaseConfig: put("admin/config/set-db-and-redis-config"),

  // 系统开关
  admin_getSwitchConfig: get("admin/switch/info", () => undefined),

  admin_saveSwitchConfig: put("admin/switch/update"),
}
