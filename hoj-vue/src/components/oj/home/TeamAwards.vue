<template>
  <el-card data-testid="team-awards">
    <h2 slot="header" class="awards-title">
      <i class="el-icon-trophy" aria-hidden="true"></i> {{ $t('m.Team_Awards') }}
    </h2>

    <div v-loading="loading" class="awards-content" :aria-busy="loading">
      <p v-if="loadError" class="awards-state" role="status">{{ $t('m.Team_Award_Load_Error') }}</p>
      <p v-else-if="!loading && !awards.length" class="awards-state">{{ $t('m.Team_Award_Empty') }}</p>
      <el-timeline v-if="awards.length" class="award-timeline">
        <el-timeline-item
          v-for="award in awards"
          :key="award.id"
          :timestamp="award.awardDate.replace(/-/g, '/')"
          placement="top"
        >
          <article class="award-entry">
            <div class="award-heading">
              <h3>{{ award.competitionName }}</h3>
              <el-tag class="award-medal" size="small" effect="plain" :type="medalTagTypes[award.medal]" :data-medal="award.medal">
                {{ award.awardName }}
              </el-tag>
            </div>
            <div class="award-members">
              <span class="award-members-label">{{ $t('m.Team_Award_Members') }}</span>
              <span v-for="(name, index) in award.members" :key="index" class="award-member">{{ name }}</span>
            </div>
          </article>
        </el-timeline-item>
      </el-timeline>
      <el-pagination
        v-if="total > pageSize"
        small
        layout="prev, pager, next"
        :pager-count="5"
        :current-page="currentPage"
        :page-size="pageSize"
        :total="total"
        :disabled="loading"
        @current-change="loadAwards"
      />
    </div>
  </el-card>
</template>

<script>
import api from '@/common/api'

export default {
  name: 'TeamAwards',
  data() {
    return {
      awards: [],
      medalTagTypes: { gold: 'warning', silver: 'info', bronze: 'danger' },
      currentPage: 1,
      pageSize: 10,
      total: 0,
      loading: true,
      loadError: false,
    }
  },
  mounted() {
    this.loadAwards(1)
  },
  methods: {
    async loadAwards(page) {
      this.loading = true
      this.loadError = false
      try {
        const { data: { data } } = await api.getTeamAwards(page, this.pageSize)
        this.awards = data.records
        this.total = data.total
        this.currentPage = page
      } catch (error) {
        this.loadError = true
      } finally {
        this.loading = false
      }
    },
  },
}
</script>

<style scoped>
.awards-title {
  margin: 0;
  color: #409eff;
  font-size: 20px;
  line-height: 28px;
  font-weight: 600;
}

.awards-content {
  min-height: 48px;
}

.awards-state {
  margin: 0;
  padding: 16px 0;
  color: #606266;
  text-align: center;
}

.award-timeline {
  padding-left: 4px;
}

.award-entry {
  padding: 16px;
  border: 1px solid #e4e7ed;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(48, 49, 51, 0.06);
}

.award-heading,
.award-members {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.award-heading {
  justify-content: space-between;
}

.award-heading h3 {
  flex: 1 1 160px;
  margin: 0;
  color: #303133;
  font-size: 16px;
  line-height: 24px;
  font-weight: 600;
  overflow-wrap: anywhere;
}

.award-medal {
  max-width: 100%;
  height: auto;
  white-space: normal;
  overflow-wrap: anywhere;
}

.award-member {
  padding: 2px 8px;
  border: 1px solid;
  font-size: 12px;
  line-height: 16px;
  overflow-wrap: anywhere;
}

.award-members {
  margin-top: 12px;
}

.award-members-label {
  color: #606266;
  font-size: 14px;
  line-height: 20px;
}

.award-member {
  color: #235b91;
  background: #ecf5ff;
  border-color: #c6e2ff;
  border-radius: 9999px;
}
</style>
