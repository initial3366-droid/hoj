import ajax, { get } from './http'

export default {
  getTeamAwards: get("team-awards", (currentPage, limit) => ({ currentPage, limit })),
  // Home页的请求
  getWebsiteConfig() {
    return ajax('/api/get-website-config', 'get', {
    })
  },
  getHomeCarousel() {
    return ajax('/api/home-carousel', 'get', {
    })
  },
  getRecentContests() {
    return ajax('/api/get-recent-contest', 'get', {
    })
  },
  getRecentOtherContests() {
    return ajax('/api/get-recent-other-contest', 'get', {
    })
  },
  getAnnouncementList: get("get-common-announcement",
    (currentPage, limit) => ({ currentPage: currentPage, limit: limit })),
  getRecent7ACRank() {
    return ajax('/api/get-recent-seven-ac-rank', 'get', {
    })
  },
  getLastWeekSubmissionStatistics: get("get-last-week-submission-statistics", (forceRefresh) => ({ forceRefresh })),

  getRecentUpdatedProblemList(){
    return ajax('/api/get-recent-updated-problem', 'get', {
    })
  },
}
