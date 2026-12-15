import ajax, { get, post, put, remove } from './http'

export default {
  // 讨论页相关请求
  getCategoryList: get("discussion-category", () => undefined),

  upsertCategoryList: post("discussion-category"),

  getDiscussionList(limit, searchParams) {
    let params = {
      limit
    }
    Object.keys(searchParams).forEach((element) => {
      if (searchParams[element] !== '' && searchParams[element] !== null && searchParams[element] !== undefined) {
        params[element] = searchParams[element]
      }
    })
    return ajax("/api/get-discussion-list", 'get', {
      params
    })
  },

  getDiscussion: get("get-discussion-detail", (did) => ({ did })),

  addDiscussion: post("discussion"),

  updateDiscussion: put("discussion"),

  deleteDiscussion: remove("discussion", (did) => ({ did })),

  toLikeDiscussion: get("discussion-like", (did, toLike) => ({ did, toLike })),
  toReportDiscussion: post("discussion-report"),

  getCommentList: get("comments"),

  addComment: post("comment"),

  deleteComment(data) {
    return ajax("/api/comment", 'delete', {
      data
    })
  },

  toLikeComment: get("comment-like", (cid, toLike, sourceId, sourceType) => ({ cid, toLike, sourceId, sourceType })),

  addReply: post("reply"),

  deleteReply(data) {
    return ajax("/api/reply", 'delete', {
      data
    })
  },

  getAllReply: get("reply", (commentId, cid) => ({ commentId, cid })),
}
