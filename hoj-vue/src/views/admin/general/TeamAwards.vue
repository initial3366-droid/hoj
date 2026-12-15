<template>
  <el-card>
    <div slot="header">
      <span class="panel-title home-title">{{ $t('m.Team_Award_Admin') }}</span>
    </div>
    <div class="create">
      <el-button type="primary" size="small" icon="el-icon-plus" @click="openForm()">
        {{ $t('m.Team_Award_Add') }}
      </el-button>
    </div>

    <p v-if="loadError" role="status">{{ $t('m.Team_Award_Load_Error') }}</p>
    <vxe-table :loading="loading" :data="awards" :empty-text="$t('m.Team_Award_Empty')" auto-resize stripe>
      <vxe-table-column field="awardDate" :title="$t('m.Team_Award_Date')" min-width="120" />
      <vxe-table-column field="competitionName" :title="$t('m.Team_Award_Competition')" min-width="180" />
      <vxe-table-column field="awardName" :title="$t('m.Team_Award_Prize')" min-width="130" />
      <vxe-table-column :title="$t('m.Team_Award_Members')" min-width="150">
        <template v-slot="{ row }">{{ row.members.map(member => member.name).join('、') }}</template>
      </vxe-table-column>
      <vxe-table-column :title="$t('m.Option')" min-width="150">
        <template v-slot="{ row }">
          <el-tooltip effect="dark" :content="$t('m.Edit')" placement="top">
            <el-button
              type="primary" size="mini" icon="el-icon-edit-outline"
              :aria-label="$t('m.Edit')" @click="openForm(row)"
            />
          </el-tooltip>
          <el-tooltip effect="dark" :content="$t('m.Delete')" placement="top">
            <el-button
              type="danger" size="mini" icon="el-icon-delete-solid"
              :aria-label="$t('m.Delete')" @click="remove(row)"
            />
          </el-tooltip>
        </template>
      </vxe-table-column>
    </vxe-table>
    <Pagination
      v-if="total > pageSize"
      :current="currentPage"
      :page-size="pageSize"
      :total="total"
      :disabled="loading"
      @on-change="loadAwards"
    />

    <el-dialog
      v-if="editorOpen"
      :title="$t(editingId ? 'm.Team_Award_Edit' : 'm.Team_Award_Add')"
      :visible.sync="editorOpen"
      :close-on-click-modal="false"
      :show-close="!saving"
      :close-on-press-escape="!saving"
      width="min(560px, 92vw)"
      append-to-body
    >
      <el-form ref="awardForm" :model="form" :rules="rules" label-position="top">
        <el-form-item prop="competitionName" :label="$t('m.Team_Award_Competition')">
          <el-input v-model.trim="form.competitionName" :placeholder="$t('m.Team_Award_Competition_Placeholder')" maxlength="200" />
        </el-form-item>
        <el-form-item prop="awardName" :label="$t('m.Team_Award_Prize')">
          <el-input v-model.trim="form.awardName" :placeholder="$t('m.Team_Award_Prize_Placeholder')" maxlength="100" />
        </el-form-item>
        <el-form-item prop="awardDate" :label="$t('m.Team_Award_Date')">
          <el-date-picker v-model="form.awardDate" type="date" value-format="yyyy-MM-dd"
            :placeholder="$t('m.Team_Award_Date_Placeholder')" />
        </el-form-item>
        <el-form-item prop="memberNames" :label="$t('m.Team_Award_Members')" required>
          <div v-for="(_, index) in form.memberNames" :key="index" class="award-member-input">
            <el-input v-model.trim="form.memberNames[index]" size="small" maxlength="50"
              :placeholder="$t('m.Team_Award_Member_Name')" />
            <el-button size="small" icon="el-icon-minus" :aria-label="$t('m.Team_Award_Remove_Member')"
              :disabled="form.memberNames.length === 1" @click="form.memberNames.splice(index, 1)" />
          </div>
          <el-button size="small" icon="el-icon-plus" :disabled="form.memberNames.length >= maxMembers"
            @click="form.memberNames.push('')">{{ $t('m.Team_Award_Add_Member') }}</el-button>
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button type="danger" :disabled="saving" @click="editorOpen = false">{{ $t('m.Cancel') }}</el-button>
        <el-button type="primary" :loading="saving" @click="save">{{ $t('m.Save') }}</el-button>
      </span>
    </el-dialog>
  </el-card>
</template>

<script>
import api from '@/common/api'
import myMessage from '@/common/message'
import Pagination from '@/components/oj/common/Pagination.vue'

export default {
  name: 'AdminTeamAwards',
  components: { Pagination },
  data() {
    return {
      awards: [],
      currentPage: 1,
      pageSize: 10,
      total: 0,
      loading: true,
      loadError: false,
      editorOpen: false,
      saving: false,
      editingId: null,
      form: {},
      maxMembers: 3,
    }
  },
  computed: {
    rules() {
      const required = { required: true, message: this.$t('m.Team_Award_Required'), trigger: 'change' }
      return {
        competitionName: [required],
        awardName: [required],
        awardDate: [required],
        memberNames: [{ validator: this.validateMemberNames }],
      }
    },
  },
  mounted() {
    this.loadAwards(1)
  },
  methods: {
    async loadAwards(page) {
      this.loading = true
      this.loadError = false
      try {
        const { data: { data } } = await api.admin_getTeamAwards(page, this.pageSize)
        this.awards = data.records
        this.total = data.total
        this.currentPage = page
      } catch (error) {
        this.loadError = true
      } finally {
        this.loading = false
      }
    },
    openForm(award) {
      const members = award ? award.members : []
      this.editingId = award ? award.id : null
      this.form = {
        competitionName: award ? award.competitionName : '',
        awardName: award ? award.awardName : '',
        awardDate: award ? award.awardDate : '',
        memberNames: members.length ? members.map(member => member.name) : [''],
      }
      this.editorOpen = true
    },
    validateMemberNames(rule, names, callback) {
      if (!names.length || names.length > this.maxMembers) {
        callback(new Error(this.$t('m.Team_Award_Member_Count')))
      } else if (names.some(name => !name.trim())) {
        callback(new Error(this.$t('m.Team_Award_Member_Required')))
      } else {
        callback()
      }
    },
    save() {
      this.$refs.awardForm.validate(async valid => {
        if (!valid || this.saving) return
        this.saving = true
        const editingId = this.editingId
        try {
          await api.admin_saveTeamAward(editingId, this.form)
          myMessage.success(this.$t(editingId ? 'm.Update_Successfully' : 'm.Add_Successfully'))
          this.editorOpen = false
          await this.loadAwards(editingId ? this.currentPage : 1)
        } catch (error) {
          // The API client shows the server message.
        } finally {
          this.saving = false
        }
      })
    },
    async remove(award) {
      try {
        await this.$confirm(this.$t('m.Team_Award_Delete_Confirm'), this.$t('m.Warning'), {
          confirmButtonText: this.$t('m.OK'),
          cancelButtonText: this.$t('m.Cancel'),
          type: 'warning',
        })
        await api.admin_deleteTeamAward(award.id)
        myMessage.success(this.$t('m.Delete_successfully'))
        const page = this.awards.length === 1 ? Math.max(1, this.currentPage - 1) : this.currentPage
        await this.loadAwards(page)
      } catch (error) {
        // Cancellations are expected and the API client reports server errors.
      }
    },
  },
}
</script>

<style scoped>
.create {
  margin-bottom: 5px;
}

.award-member-input {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
}
</style>
