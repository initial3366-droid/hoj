<template>
  <div v-loading="loading" class="challenge">
    <ContestLayout v-if="detail" :title="problem.problemId + ' · ' + problem.title">
      <template slot="summary">
        <el-row type="flex" justify="space-between" align="middle" class="summary">
          <el-col :span="15"><HeuristicTags :tags="detail.tags" /></el-col>
          <el-col :span="9" class="right">
            <el-button plain size="small" @click="$router.push('/heuristic')">
              <i class="el-icon-back"></i> {{ $t('m.Problem_List') }}
            </el-button>
            <el-button type="warning" size="small" @click="changeTab('rank')">
              <i class="fa fa-trophy"></i> {{ $t('m.Total_Score') }} {{ problem.ioScore }}
            </el-button>
          </el-col>
        </el-row>
        <template v-if="start && end">
          <ContestTime :start="problem.heuristicStartTime" :end="problem.heuristicEndTime" />
          <el-progress :percentage="progress" :show-text="false" :stroke-width="10" color="#09be24" />
          <div class="status">
            <el-tag size="medium" effect="dark" :type="pending ? '' : ended ? 'info' : 'success'">
              <i class="fa fa-circle"></i> {{ $t(pending ? 'm.Scheduled' : ended ? 'm.Ended' : 'm.Running') }}
            </el-tag>
          </div>
        </template>
      </template>
      <el-tabs :value="tab" :before-leave="changeTab">
        <el-tab-pane name="intro" lazy>
          <span slot="label"><i class="el-icon-s-home"></i>&nbsp;{{ $t('m.Heuristic_Intro') }}</span>
          <el-card class="box-card">
            <Markdown :content="problem.heuristicIntro || problem.description" />
          </el-card>
        </el-tab-pane>
        <el-tab-pane name="info" :disabled="!canView" lazy>
          <span slot="label"><i class="fa fa-file-text-o"></i>&nbsp;{{ $t('m.Heuristic_Info') }}</span>
          <el-card v-if="canView" class="box-card">
            <ProblemStatement :problem="problem" :examples="examples" />
          </el-card>
        </el-tab-pane>
        <el-tab-pane name="submit" :disabled="pending || ended" lazy>
          <span slot="label"><i class="fa fa-list"></i>&nbsp;{{ $t('m.Submit') }}</span>
        </el-tab-pane>
        <el-tab-pane name="rank" lazy>
          <span slot="label"><i class="fa fa-bar-chart"></i>&nbsp;{{ $t('m.Heuristic_Rank') }}</span>
          <transition name="el-zoom-in-bottom">
            <HeuristicRank v-if="tab === 'rank'" :problem-id="problem.problemId" mode="rank" />
          </transition>
        </el-tab-pane>
        <el-tab-pane name="scores" lazy>
          <span slot="label"><i class="el-icon-menu"></i>&nbsp;{{ $t('m.Heuristic_All') }}</span>
          <transition name="el-zoom-in-bottom">
            <HeuristicRank v-if="tab === 'scores'" :problem-id="problem.problemId" mode="scores" />
          </transition>
        </el-tab-pane>
      </el-tabs>
    </ContestLayout>
    <el-card v-else-if="!loading"><el-empty :description="$t('m.Page_Not_Found')" /></el-card>
  </div>
</template>

<script>
import ContestTime from '@/components/oj/contest/ContestTime'
import ContestLayout from '@/components/oj/contest/ContestLayout'
import api from '@/common/api'
import utils from '@/common/utils'
import ProblemStatement from '@/components/oj/common/ProblemStatement'
import Markdown from '@/components/oj/common/Markdown'
import HeuristicRank from './HeuristicRank.vue'
import HeuristicTags from './HeuristicTags.vue'

export default {
  components: { ContestLayout, ContestTime, ProblemStatement, Markdown, HeuristicRank, HeuristicTags },
  data() {
    return { detail: null, loading: false, now: Date.now() }
  },
  beforeDestroy() {
    clearInterval(this.timer)
  },
  computed: {
    start() { return new Date(this.problem.heuristicStartTime).getTime() },
    end() { return new Date(this.problem.heuristicEndTime).getTime() },
    canView() { return !!this.detail && this.detail.canViewStatement },
    pending() { return this.now < this.start },
    ended() { return !!this.end && this.now >= this.end },
    progress() {
      return Math.max(0, Math.min(100, Math.floor(100 * (this.now - this.start) / (this.end - this.start))))
    },
    tab() {
      const tab = this.$route.query.tab
      if (tab === 'info' && this.canView) return 'info'
      return ['rank', 'scores'].includes(tab) ? tab : 'intro'
    },
    problem() { return this.detail ? this.detail.problem : {} },
    examples() { return this.problem.examples ? utils.stringToExamples(this.problem.examples) : [] }
  },
  watch: {
    '$store.getters.isAuthenticated'() {
      this.detail = null
      this.load(this.$route.params.problemID)
    },
    '$route.params.problemID': {
      immediate: true,
      handler(id) {
        clearInterval(this.timer)
        this.detail = null
        this.load(id)
      }
    }
  },
  methods: {
    async load(id) {
      this.loading = true
      try {
        const authenticated = this.$store.getters.isAuthenticated
        const { data } = await api.getProblem(id)
        if (this._isDestroyed || authenticated !== this.$store.getters.isAuthenticated) return
        if (this.$route.params.problemID !== id || !data.data.problem.isHeuristic) return
        this.detail = data.data
        const offset = this.detail.serverTime - Date.now()
        this.now = Date.now() + offset
        clearInterval(this.timer)
        if (this.end && !this.ended) {
          this.timer = setInterval(() => {
            const wasPending = this.pending
            this.now = Date.now() + offset
            if (this.ended) {
              clearInterval(this.timer)
              if (!this.$store.getters.isAdminRole) this.detail.canViewStatement = false
              this.load(id)
            } else if (wasPending && !this.pending) {
              this.load(id)
            }
          }, 1000)
        }
        this.$store.dispatch('changeDomTitle', { title: this.problem.title })
      } catch {
        // The shared API handler displays the server error.
      } finally {
        if (this.$route.params.problemID === id) this.loading = false
      }
    },
    changeTab(tab) {
      if (tab === 'info' && !this.canView) return false
      if (tab === 'submit') {
        if (this.pending || this.ended) return false
        this.$router.push('/heuristic/' + encodeURIComponent(this.problem.problemId) + '/submit')
        return false
      }
      if (tab !== this.tab) this.$router.push({ path: this.$route.path, query: tab === 'intro' ? {} : { tab } })
    }
  }
}
</script>

<style scoped>
.challenge { min-height: 220px; color: #303133; }
.summary { margin-top: 10px; }
.status { text-align: center; margin-top: 12px; }
@media (max-width: 767px) {
  .challenge /deep/ .el-tabs__item { padding: 0 8px; }
  .challenge /deep/ .el-tabs__item i { display: none; }
  .challenge /deep/ .el-card__body { padding: 14px; }
  .summary .el-button { margin: 3px 0; }
}
</style>
