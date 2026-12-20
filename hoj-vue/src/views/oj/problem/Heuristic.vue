<template>
  <el-card shadow>
    <div slot="header">
      <span class="panel-title">{{ $t('m.Heuristic') }}</span>
      <div class="filter-row">
        <vxe-input v-model="keyword" :placeholder="$t('m.Enter_keyword')" type="search" size="medium"
          @keyup.enter.native="load(1)" @search-click="load(1)" />
      </div>
    </div>
    <div v-loading="loading">
      <el-empty v-if="!loading && !rows.length" />
      <ol id="contest-list">
        <li v-for="row in rows" :key="row.pid">
          <el-row type="flex" align="middle">
            <el-col :xs="6" :sm="4" :md="3" :lg="2">
              <el-image class="trophy" :src="trophy" fit="contain" />
            </el-col>
            <el-col :xs="18" :sm="20" :md="21" :lg="22" class="contest-main">
              <p class="title">
                <router-link class="entry" :to="{name: 'HeuristicDetails', params: {problemID: row.problemId}}">
                  {{ row.title }}
                </router-link>
              </p>
              <ul class="detail">
                <li>{{ row.problemId }}</li>
                <li><i class="fa fa-trophy"></i> {{ $t('m.Total_Score') }} {{ row.score }}</li>
                <li><i class="el-icon-menu"></i> {{ $t('m.Heuristic_Attempts') }} {{ row.total }}</li>
                <li v-if="row.heuristicStartTime"><i class="fa fa-hourglass-start"></i>
                  {{ $t('m.StartAt') }} {{ row.heuristicStartTime | localtime }}</li>
                <li v-if="row.heuristicEndTime"><i class="fa fa-hourglass-end"></i>
                  {{ $t('m.EndAt') }} {{ row.heuristicEndTime | localtime }}</li>
                <li><HeuristicTags :tags="row.tags" /></li>
              </ul>
            </el-col>
          </el-row>
        </li>
      </ol>
    </div>
    <el-pagination v-if="total > 10" :total="total" :current-page="page"
      layout="prev, pager, next" @current-change="load" />
  </el-card>
</template>

<script>
import api from '@/common/api'
import HeuristicTags from './HeuristicTags.vue'

export default {
  components: { HeuristicTags },
  data() {
    return { trophy: require('@/assets/oi.jpg'), rows: [], total: 0, keyword: '', page: 1, loading: false, request: 0 }
  },
  created() {
    this.load(1)
  },
  methods: {
    async load(page) {
      const request = ++this.request
      this.loading = true
      try {
        const { data } = await api.getProblemList({
          heuristic: true, currentPage: page, limit: 10, keyword: this.keyword.trim()
        })
        if (request !== this.request) return
        this.page = page
        this.rows = data.data.records
        this.total = data.data.total
      } finally {
        if (request === this.request) this.loading = false
      }
    }
  }
}
</script>

<style scoped src="@/components/oj/contest/contestList.css"></style>
<style scoped>
#contest-list > li { border-left: 4px solid #409eff; }
.trophy { width: 100px; max-width: 90%; }
.detail i { color: #3091f2; }
@media (max-width: 768px) {
  #contest-list > li { margin-left: 0; }
  .filter-row { float: none; margin-top: 10px; }
}
</style>
