<template>
  <el-dialog
    :title="$t('m.Contest_Roster_View')"
    :visible="true"
    :show-close="!removingId"
    :close-on-press-escape="!removingId"
    :close-on-click-modal="false"
    width="min(560px, 92vw)"
    @close="$emit('close')"
  >
    <p class="contest-name">{{ contest.title }}</p>
    <el-table v-loading="loading" :data="students" row-key="registrationId"
      :empty-text="$t(loadError ? 'm.Contest_Roster_Load_Error' : 'm.Contest_Roster_Empty')">
      <el-table-column :label="$t('m.Student_Number')" min-width="115">
        <template slot-scope="{ row }">{{ row.studentNumber || '—' }}</template>
      </el-table-column>
      <el-table-column :label="$t('m.Contest_Roster_Name')" min-width="105">
        <template slot-scope="{ row }">{{ row.realName || '—' }}</template>
      </el-table-column>
      <el-table-column :label="$t('m.Option')" width="80">
        <template slot-scope="{ row }">
          <el-button type="text" :disabled="Boolean(removingId)"
            :loading="removingId === row.registrationId" @click="remove(row)">
            {{ $t('m.Remove') }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-if="total > pageSize" small layout="prev, pager, next"
      :current-page="currentPage" :page-size="pageSize" :total="total"
      :disabled="loading || Boolean(removingId)" @current-change="loadRoster" />
    <template slot="footer">
      <el-button :disabled="Boolean(removingId)" @click="$emit('close')">{{ $t('m.Close') }}</el-button>
    </template>
  </el-dialog>
</template>

<script>
import api from '@/common/api'

export default {
  name: 'ContestRosterList',
  props: { contest: { type: Object, required: true } },
  data() {
    return {
      students: [],
      currentPage: 1,
      pageSize: 10,
      total: 0,
      loading: true,
      loadError: false,
      removingId: null,
    }
  },
  mounted() {
    this.loadRoster(1)
  },
  methods: {
    async loadRoster(page) {
      this.loading = true
      this.loadError = false
      try {
        const { data: { data } } = await api.admin_getContestRoster(this.contest.id, page, this.pageSize)
        this.students = data.records
        this.total = data.total
        this.currentPage = page
      } catch (error) {
        this.loadError = true
      } finally {
        this.loading = false
      }
    },
    async remove(student) {
      this.removingId = student.registrationId
      try {
        await this.$confirm(this.$t('m.Contest_Roster_Remove_Confirm'), this.$t('m.Warning'), { type: 'warning' })
        await api.admin_removeContestRegistration(this.contest.id, student.registrationId)
        const page = this.students.length === 1 ? Math.max(1, this.currentPage - 1) : this.currentPage
        await this.loadRoster(page)
      } catch (error) {
        // The API client displays server errors. A cancelled confirmation needs no message.
      } finally {
        this.removingId = null
      }
    },
  },
}
</script>

<style scoped>
.contest-name {
  margin-top: 0;
  font-weight: 600;
}
</style>
