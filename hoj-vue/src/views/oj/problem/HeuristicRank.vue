<template>
  <section class="scores">
    <el-card v-if="!allScores" shadow>
      <div slot="header" class="panel-title">
        {{ $t('m.Heuristic_Rank') }}（{{ $t('m.Heuristic_Rule').replace(/[。.]$/, '') }}）
      </div>
      <el-row>
        <el-col :xs="24" :md="8">
          <div class="contest-rank-search contest-rank-filter">
            <el-input v-model="keyword" clearable :placeholder="$t('m.Username')"
              @clear="search" @keyup.enter.native="search">
              <el-button slot="append" icon="el-icon-search" class="search-btn"
                :aria-label="$t('m.Search')" @click="search" />
            </el-input>
          </div>
        </el-col>
        <el-col :xs="24" :md="16">
          <div class="contest-rank-config">
            <el-button round size="small" icon="el-icon-refresh" :loading="loading" @click="load()">{{ $t('m.Refresh') }}</el-button>
            <el-popover trigger="click" placement="bottom-end">
              <el-button slot="reference" round size="small">{{ $t('m.Contest_Rank_Setting') }}</el-button>
              <el-switch v-model="autoRefresh" :active-text="$t('m.Auto_Refresh') + ' (10s)'" />
            </el-popover>
          </div>
        </el-col>
      </el-row>
      <vxe-table round border auto-resize size="medium" align="center" :data="rows" :loading="loading">
        <vxe-table-column field="position" :width="compact ? 48 : 58" :title="$t('m.Contest_Rank_Seq')">
          <template #default="{ row }"><RankBox :num="row.position" /></template>
        </vxe-table-column>
        <vxe-table-column field="username" :min-width="compact ? 100 : 190" :title="$t('m.User')" header-align="center" align="left">
          <template #default="{ row }">
            <div class="contest-rank-user-box">
              <Avatar v-if="!compact" :username="row.username" :size="37" :inline="true" color="#FFF" :src="row.avatar" />
              <router-link class="contest-rank-user-info" :to="profile(row)">
                <span class="contest-username" :title="row.username">
                  <span v-if="row.uid === user.uid" class="contest-rank-flag">Own</span>{{ row.username }}
                </span>
                <span v-if="row.school" class="contest-school" :title="row.school">{{ row.school }}</span>
              </router-link>
            </div>
          </template>
        </vxe-table-column>
        <vxe-table-column field="score" :min-width="compact ? 88 : 115" :title="$t('m.Total_Score')">
          <template #default="{ row }">
            <router-link :to="{ path: $route.path, query: { tab: 'scores', author: row.username } }">
              <strong>{{ Number(row.score).toFixed(4) }}</strong>
            </router-link>
          </template>
        </vxe-table-column>
        <vxe-table-column field="attempts" :min-width="compact ? 80 : 95" :title="$t('m.Heuristic_Attempts')" />
      </vxe-table>
      <Pagination v-bind="pagination" @on-change="load" @on-page-size-change="resize" />
    </el-card>
    <template v-else>
      <el-card shadow>
        <div slot="header" class="filters">
          <span class="panel-title">{{ $t('m.Heuristic_All') }}</span>
          <el-switch v-if="user.username" v-model="mine" :active-text="$t('m.Mine')" :inactive-text="$t('m.All')" @change="search" />
          <el-dropdown @command="filterStatus">
            <span class="el-dropdown-link">{{ status === '' ? $t('m.All') : statuses[status].name }} <i class="el-icon-caret-bottom"></i></span>
            <el-dropdown-menu slot="dropdown">
              <el-dropdown-item command="all">{{ $t('m.All') }}</el-dropdown-item>
              <el-dropdown-item v-for="code in codes" :key="code" :command="code">{{ statuses[code].name }}</el-dropdown-item>
            </el-dropdown-menu>
          </el-dropdown>
          <vxe-input v-model="keyword" :disabled="mine" :placeholder="$t('m.Enter_Author')" type="search"
            size="medium" @keyup.enter.native="search" @search-click="search" />
          <el-button size="small" icon="el-icon-refresh" :loading="loading" @click="load()">{{ $t('m.Refresh') }}</el-button>
        </div>
        <vxe-table border="inner" stripe highlight-current-row highlight-hover-row align="center"
          auto-resize :data="rows" :loading="loading">
          <vxe-table-column field="submitId" :title="$t('m.Run_ID')" :width="compact ? 68 : 88" />
          <vxe-table-column v-if="!compact" field="problemId" :title="$t('m.Problem')" min-width="100" show-overflow />
          <vxe-table-column field="status" :title="$t('m.Status')" :min-width="compact ? 168 : 196">
            <template #default="{ row }">
              <span v-if="statuses[row.status]" :class="'el-tag el-tag--medium status-' + statuses[row.status].color">{{ statuses[row.status].name }}</span>
              <span v-else>--</span>
            </template>
          </vxe-table-column>
          <vxe-table-column field="score" :title="$t('m.Score')"  :min-width="compact ? 100 : 110">
            <template #default="{ row }">
              <el-tag effect="plain" size="medium" :type="statuses[row.status] && statuses[row.status].type">
                <strong>{{ Number(row.score).toFixed(4) }}</strong>
              </el-tag>
            </template>
          </vxe-table-column>
          <vxe-table-column field="time" :title="$t('m.Time')" min-width="90">
            <template #default="{ row }">{{ utils.submissionTimeFormat(row.time) }}</template>
          </vxe-table-column>
          <vxe-table-column field="memory" :title="$t('m.Memory')" min-width="96">
            <template #default="{ row }">{{ utils.submissionMemoryFormat(row.memory) }}</template>
          </vxe-table-column>
          <vxe-table-column field="length" :title="$t('m.Length')" min-width="96">
            <template #default="{ row }">{{ utils.submissionLengthFormat(row.length) }}</template>
          </vxe-table-column>
          <vxe-table-column field="language" :title="$t('m.Language')" min-width="96" show-overflow />
          <vxe-table-column field="username" :title="$t('m.Author')" min-width="110" show-overflow>
            <template #default="{ row }"><router-link :to="profile(row)">{{ row.username }}</router-link></template>
          </vxe-table-column>
          <vxe-table-column field="submitTime" :title="$t('m.Submit_Time')" min-width="110">
            <template #default="{ row }">
              <el-tooltip :content="row.submitTime | localtime" placement="top"><span>{{ row.submitTime | fromNow }}</span></el-tooltip>
            </template>
          </vxe-table-column>
        </vxe-table>
      </el-card>
      <Pagination v-bind="pagination" @on-change="load" @on-page-size-change="resize" />
    </template>
  </section>
</template>

<script>
import Avatar from 'vue-avatar'
import RankBox from '@/components/oj/common/RankBox'
import Pagination from '@/components/oj/common/Pagination'
import { JUDGE_STATUS } from '@/common/constants'
import utils from '@/common/utils'
import api from '@/common/api'

export default {
  components: { Avatar, RankBox, Pagination },
  props: { problemId: { type: String, required: true }, mode: String },
  data() {
    return {
      compact: window.innerWidth < 768, rows: [], page: 1, total: 0, limit: 20, loading: false, request: 0,
      statuses: JUDGE_STATUS, codes: [0, 8, -1, 1, 2, 3, -2, -3], utils,
      keyword: '', username: '', status: '', mine: false, autoRefresh: false
    }
  },
  computed: {
    allScores() { return this.mode === 'scores' },
    user() { return this.$store.getters.userInfo },
    pagination() {
      return { total: this.total, current: this.page, pageSize: this.limit,
        pageSizes: [10, 20, 30, 50, 100], layout: 'prev, pager, next, sizes' }
    }
  },
  watch: {
    '$route.query.author': {
      immediate: true,
      handler(author) {
        this.keyword = this.allScores && typeof author === 'string' ? author : ''
        this.username = this.keyword
        this.mine = false
        this.load(1)
      }
    },
    autoRefresh(enabled) {
      clearInterval(this.timer)
      if (enabled) this.timer = setInterval(() => {
        if (!this.loading && !document.hidden) this.load()
      }, 10000)
    }
  },
  mounted() {
    window.addEventListener('resize', this.updateLayout)
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.updateLayout)
    clearInterval(this.timer)
    this.request++
  },
  methods: {
    updateLayout() { this.compact = window.innerWidth < 768 },
    profile({ uid, username }) { return { path: '/user-home', query: { uid, username } } },
    resize(size) { this.limit = size; this.load(1) },
    filterStatus(value) { this.status = value === 'all' ? '' : value; this.load(1) },
    search() {
      this.username = this.keyword.trim()
      this.load(1)
    },
    async load(page = this.page) {
      const request = ++this.request
      this.loading = true
      const author = this.mine ? this.user.username :
        (this.allScores && this.username && this.username === this.$route.query.author ? this.username : undefined)
      try {
        const { data } = await api.getHeuristicScores({
          problemId: this.problemId, allScores: this.allScores, currentPage: page, limit: this.limit,
          author, username: author ? undefined : this.username || undefined,
          status: this.status === '' ? undefined : this.status
        })
        if (request !== this.request) return
        this.total = data.data.total
        if (page > 1 && !data.data.records.length) return this.load(1)
        this.page = page
        this.rows = data.data.records
      } catch {
        if (request === this.request) { this.rows = []; this.total = 0 }
      } finally {
        if (request === this.request) this.loading = false
      }
    }
  }
}
</script>

<style scoped>
.scores { display: flow-root; }
.filters { display: flex; align-items: center; flex-wrap: wrap; gap: 12px 24px; }
.filters .panel-title { margin-right: auto; }
.filters .vxe-input { width: 200px; }
.el-dropdown-link, .scores a { color: rgb(87, 163, 243); cursor: pointer; }
.contest-rank-user-box { align-items: center; gap: 12px; }
.scores strong { font-variant-numeric: tabular-nums; font-weight: 500; }
@media (max-width: 767px) {
  .scores .panel-title { font-size: 16px !important; }
  .contest-rank-user-info { text-align: center; }
  .contest-rank-flag { display: none; }
  .filters { gap: 10px; }
  .filters .panel-title { flex-basis: 100%; }
  .filters .vxe-input { flex: 1; min-width: 130px; }
  .scores /deep/ .page { margin: 14px 0 0; max-width: 100%; overflow: auto; }
}
</style>
