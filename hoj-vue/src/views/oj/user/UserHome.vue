<template>
  <main class="user-home" v-loading="loading">
    <el-tabs v-model="activeTab" class="profile-tabs" type="card" stretch>
      <el-tab-pane :label="$t('m.Personal_Profile')" name="overview">
        <div class="profile-overview">
          <el-card class="profile-card">
            <header class="profile-header">
              <avatar
                class="profile-avatar"
                :username="displayName"
                :inline="true"
                :size="112"
                :style="avatarStyle"
                color="#fff"
                :src="profile.avatar"
              />
              <div class="profile-identity">
                <div class="profile-name">
                  <h1>{{ displayName }}</h1>
                  <i v-if="profile.gender === 'male'" class="fa fa-mars gender-male" aria-hidden="true"></i>
                  <i v-else-if="profile.gender === 'female'" class="fa fa-venus gender-female" aria-hidden="true"></i>
                  <el-tag v-if="profile.titleName" size="small" effect="dark" :color="profile.titleColor">{{ profile.titleName }}</el-tag>
                  <el-tag v-if="extraNickname" size="small" effect="plain" type="info">{{ extraNickname }}</el-tag>
                </div>
                <p class="profile-class">
                  <i class="fa fa-graduation-cap" aria-hidden="true"></i>
                  <span>{{ $t('m.UserHome_Class') }} {{ (profile.school || '').trim() || '—' }}</span>
                </p>
                <div v-if="profile.github || profile.blog" class="profile-meta">
                  <el-link v-if="profile.github" :href="profile.github" target="_blank" rel="noopener noreferrer"
                    type="primary" icon="fa fa-github">{{ $t('m.Github') }}</el-link>
                  <el-link v-if="profile.blog" :href="profile.blog" target="_blank" rel="noopener noreferrer"
                    type="primary" icon="fa fa-share-alt-square">{{ $t('m.Blog') }}</el-link>
                </div>
              </div>
              <div class="profile-summary">
                <el-tooltip :disabled="!profile.recentLoginTime" :content="profile.recentLoginTime | localtime" placement="top">
                  <el-tag class="recent-login" type="success" effect="plain">
                    {{ $t('m.Recent_login_time') }}{{ profile.recentLoginTime ? formatRecentLogin : '—' }}
                  </el-tag>
                </el-tooltip>
                <div class="signature-body">
                  <Markdown v-if="profile.signature" :isAvoidXss="true" :content="profile.signature" />
                  <p v-else class="empty-text">{{ $t('m.Not_set_yet') }}</p>
                </div>
              </div>
            </header>
          </el-card>

          <section class="profile-stats">
            <el-card v-for="stat in stats" :key="stat.key" :class="['stat-card', stat.key]" shadow="never">
              <p class="stat-label"><i :class="stat.icon" aria-hidden="true"></i> {{ $t(stat.label) }}</p>
              <p class="stat-value">{{ stat.value }}</p>
            </el-card>
          </section>

          <el-card v-if="heatmapReady" class="profile-section heatmap-card" shadow="never">
            <h2 slot="header" class="section-title">
              <i class="el-icon-data-analysis" aria-hidden="true"></i>
              {{ $t('m.Thermal_energy_table_submitted_in_the_last_year') }}
            </h2>
            <div ref="activityCalendar" class="heatmap-scroll" tabindex="0" role="region"
              :aria-label="$t('m.Thermal_energy_table_submitted_in_the_last_year')">
              <calendar-heatmap
                :values="calendarValues"
                :end-date="calendarEndDate"
                :tooltipUnit="$t('m.Calendar_Tooltip_Uint')"
                :locale="calendarLocale"
                :range-color="['rgb(218, 226, 239)', '#9be9a8', '#40c463', '#30a14e', '#216e39']"
              />
            </div>
          </el-card>
        </div>
      </el-tab-pane>
      <el-tab-pane :label="$t('m.UserHome_Solved_Problems')" name="solved" lazy>
        <el-card class="profile-section" shadow="never">
          <section class="solved-problems">
            <template v-if="profile.solvedGroupByDifficulty">
              <h2 class="section-title">
                <i class="el-icon-set-up" aria-hidden="true"></i> {{ $t('m.Difficulty_Statistics') }}
              </h2>
              <el-collapse accordion>
                <el-collapse-item v-for="(level, key) in problemLevels" :key="key">
                  <template slot="title">
                    <span class="difficulty-row">
                      <el-tag effect="dark" :style="getLevelColor(key)">{{ getLevelName(key) }}</el-tag>
                      <span>{{ solvedByDifficulty(key).length }} {{ $t('m.Problems') }}</span>
                    </span>
                  </template>
                  <div class="problem-links">
                    <el-button v-for="problem in solvedByDifficulty(key)" :key="problem.problemId"
                      round :style="getLevelColor(key)" @click="goProblem(problem.problemId)">
                      {{ problem.problemId }}
                    </el-button>
                  </div>
                </el-collapse-item>
              </el-collapse>
            </template>
            <template v-if="solvedList.length">
              <div class="solved-heading">
                <h2 class="section-title">{{ $t('m.List_Solved_Problems') }}</h2>
                <el-button type="primary" icon="el-icon-refresh" circle
                  :aria-label="$t('m.Refresh')" @click="freshProblemDisplayID" />
              </div>
              <div class="problem-links">
                <el-button v-for="problemID in solvedList" :key="problemID" round @click="goProblem(problemID)">
                  {{ problemID }}
                </el-button>
              </div>
            </template>
            <p v-else class="empty-text">{{ $t('m.UserHome_Not_Data') }}</p>
          </section>
        </el-card>
      </el-tab-pane>
    </el-tabs>
  </main>
</template>

<script>
import { mapActions } from 'vuex'
import Avatar from 'vue-avatar'
import { CalendarHeatmap } from 'vue-calendar-heatmap'
import 'vue-calendar-heatmap/dist/vue-calendar-heatmap.css'
import api from '@/common/api'
import { addCodeBtn } from '@/common/codeblock'
import { PROBLEM_LEVEL } from '@/common/constants'
import myMessage from '@/common/message'
import utils from '@/common/utils'
import Markdown from '@/components/oj/common/Markdown'

const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']
const DAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat']

export default {
  components: { Avatar, CalendarHeatmap, Markdown },
  data() {
    return {
      profile: {},
      activeTab: 'overview',
      loading: false,
      profileRequest: 0,
      heatmapReady: false,
      calendarValues: [],
      calendarEndDate: '',
      problemLevels: PROBLEM_LEVEL,
      avatarStyle: {
        width: 'var(--profile-avatar-size)',
        height: 'var(--profile-avatar-size)',
        fontSize: 'var(--profile-avatar-type-size)',
      },
    }
  },
  computed: {
    displayName() {
      return (this.profile.realname || '').trim() || (this.profile.nickname || '').trim() || '—'
    },
    formatRecentLogin() {
      return this.$options.filters.fromNow(this.profile.recentLoginTime)
    },
    extraNickname() {
      const nickname = (this.profile.nickname || '').trim()
      return nickname === this.displayName ? '' : nickname
    },
    solvedList() {
      return this.profile.solvedList || []
    },
    stats() {
      return [
        { key: 'submission', icon: 'fa fa-th', label: 'm.UserHome_Submissions', value: this.profile.total || 0 },
        { key: 'solved', icon: 'fa fa-check-circle', label: 'm.UserHome_Solved', value: this.solvedList.length },
        { key: 'score', icon: 'fa fa-star', label: 'm.UserHome_Score',
          value: (this.profile.scoreList || []).reduce((total, score) => total + score, 0) },
        { key: 'rating', icon: 'fa fa-user-secret', label: 'm.UserHome_Rating', value: this.profile.rating || '—' },
      ]
    },
    calendarLocale() {
      return {
        months: MONTHS.map(key => this.$t('m.' + key)),
        days: DAYS.map(key => this.$t('m.' + key)),
        on: this.$t('m.on'),
        less: this.$t('m.Less'),
        more: this.$t('m.More'),
      }
    },
  },
  mounted() {
    this.loadProfile()
  },
  watch: {
    activeTab(tab) {
      if (tab === 'overview') this.$nextTick(this.scrollHeatmapToLatest)
    },
    '$route.query'() {
      this.activeTab = 'overview'
      this.loadProfile()
    },
  },
  methods: {
    ...mapActions(['changeDomTitle']),
    loadProfile() {
      const { uid, username } = this.$route.query
      const request = ++this.profileRequest
      this.loading = true
      this.heatmapReady = false
      api.getUserInfo(uid, username).then(({ data }) => {
        if (request !== this.profileRequest) return
        this.profile = data.data
        this.changeDomTitle({ title: this.displayName })
        this.loading = false
        this.$nextTick(addCodeBtn)
      }, () => {
        if (request !== this.profileRequest) return
        this.profile = {}
        this.loading = false
      })
      api.getUserCalendarHeatmap(uid, username).then(({ data }) => {
        if (request !== this.profileRequest) return
        this.calendarValues = data.data.dataList
        this.calendarEndDate = data.data.endDate
        this.heatmapReady = Boolean(this.calendarEndDate)
        this.$nextTick(this.scrollHeatmapToLatest)
      }, () => {})
    },
    scrollHeatmapToLatest() {
      const calendar = this.$refs.activityCalendar
      if (calendar) calendar.scrollLeft = calendar.scrollWidth
    },
    goProblem(problemID) {
      this.$router.push({ name: 'ProblemDetails', params: { problemID } })
    },
    freshProblemDisplayID() {
      this.loadProfile()
      myMessage.success(this.$t('m.Update_Successfully'))
    },
    getLevelColor: utils.getLevelColor,
    getLevelName: utils.getLevelName,
    solvedByDifficulty(level) {
      return (this.profile.solvedGroupByDifficulty || {})[level] || []
    },
  },
}
</script>

<style scoped>
.user-home {
  --profile-avatar-size: 112px;
  --profile-avatar-type-size: 36px;
  width: 100%;
  min-width: 0;
}

.profile-overview {
  display: grid;
  gap: 24px;
}

.profile-card /deep/ .el-card__body,
.profile-section /deep/ .el-card__body {
  padding: 24px 32px;
}

.profile-header {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px 24px;
}

.profile-avatar {
  flex: 0 0 auto;
}

.profile-identity {
  flex: 1 1 240px;
  min-width: 0;
}

.profile-name,
.profile-class,
.profile-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.profile-name h1 {
  margin: 0;
  color: #303133;
  font-size: 30px;
  line-height: 36px;
  font-weight: 600;
  overflow-wrap: anywhere;
}

.profile-name .el-tag {
  max-width: 100%;
  height: auto;
  white-space: normal;
  overflow-wrap: anywhere;
}

.profile-class {
  margin: 4px 0 0;
  color: #606266;
  font-size: 16px;
  line-height: 24px;
  overflow-wrap: anywhere;
}

.profile-meta {
  margin-top: 12px;
}

.gender-male { color: #409eff; }
.gender-female { color: #cb4a74; }

.profile-summary {
  flex: 0 1 38%;
  min-width: 0;
  align-self: flex-start;
  display: grid;
  justify-items: start;
  gap: 8px;
}

.recent-login {
  max-width: 100%;
  height: auto;
  white-space: normal;
}

.profile-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.stat-card /deep/ .el-card__body {
  min-height: 128px;
  padding: 24px;
}

.stat-label {
  margin: 0 0 8px;
  font-size: 16px;
  line-height: 24px;
  overflow-wrap: anywhere;
}

.stat-label i { margin-right: 4px; }
.stat-card.submission { background-color: #87ceeb; color: #153748; }
.stat-card.solved { background-color: #67c23a; color: #173d12; }
.stat-card.score { background-color: #e6a23c; color: #432b0b; }
.stat-card.rating { background-color: #dd6161; color: #371010; }

.stat-value {
  margin: 0;
  font-size: 30px;
  line-height: 36px;
  font-weight: 600;
  overflow-wrap: anywhere;
}

.section-title {
  margin: 0;
  color: #303133;
  font-size: 20px;
  line-height: 28px;
  font-weight: 600;
}

.section-title i { color: #409eff; }

.profile-section /deep/ .el-card__header {
  padding: 16px 32px;
}

.heatmap-scroll {
  overflow-x: auto;
  padding-bottom: 8px;
}

.heatmap-scroll:focus-visible {
  outline: 2px solid #409eff;
  outline-offset: -2px;
}

.heatmap-scroll /deep/ svg.vch__wrapper {
  display: block;
  width: calc(100% - 24px);
  min-width: 688px;
  margin-right: 24px;
  overflow: visible;
}

.heatmap-scroll /deep/ .vch__month__label:last-child {
  text-anchor: end;
  transform: translateX(6px);
}

.heatmap-scroll /deep/ rect.vch__day__square {
  cursor: pointer;
  rx: 2;
  ry: 2;
}

.profile-tabs /deep/ .el-tabs__header {
  margin-bottom: 16px;
  background: #fff;
}

.profile-tabs /deep/ .el-tabs__item {
  height: 48px;
  line-height: 48px;
  font-size: 16px;
}

.signature-body,
.solved-problems {
  overflow-wrap: anywhere;
  font-size: 16px;
  line-height: 24px;
}

.signature-body {
  width: 100%;
  overflow-x: auto;
}

.signature-body /deep/ .markdown-body > :first-child { margin-top: 0; }
.signature-body /deep/ .markdown-body > :last-child { margin-bottom: 0; }
.empty-text { margin: 0; color: #606266; }
.solved-problems .el-collapse { margin-top: 16px; }

.solved-problems /deep/ .el-collapse-item__header {
  min-height: 56px;
  font-size: 16px;
}

.difficulty-row {
  display: flex;
  width: 100%;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-right: 12px;
}

.solved-heading,
.problem-links {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.solved-heading {
  justify-content: space-between;
  margin: 16px 0;
}

.problem-links .el-button {
  max-width: 100%;
  margin: 0;
}

@media (max-width: 767px) {
  .user-home {
    --profile-avatar-size: 72px;
    --profile-avatar-type-size: 24px;
  }

  .profile-overview { gap: 16px; }

  .profile-card /deep/ .el-card__body,
  .profile-section /deep/ .el-card__body,
  .profile-section /deep/ .el-card__header,
  .stat-card /deep/ .el-card__body {
    padding: 16px;
  }

  .profile-header { gap: 12px; }
  .profile-identity { flex: 1 1 0; }
  .profile-name h1 { font-size: 24px; line-height: 32px; }
  .profile-class, .stat-label { font-size: 14px; line-height: 20px; }
  .profile-summary { flex: 1 1 100%; }
  .profile-stats { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
  .stat-card /deep/ .el-card__body { min-height: 92px; }
  .stat-value { font-size: 24px; line-height: 32px; }
  .section-title { font-size: 18px; line-height: 28px; }
  .profile-tabs /deep/ .el-tabs__item { padding: 0 8px; font-size: 14px; }
}
</style>
