<template>
  <el-dialog
    :title="$t('m.Contest_Roster_Import')"
    :visible="true"
    :close-on-click-modal="false"
    :close-on-press-escape="!loading"
    :show-close="!loading"
    width="min(560px, 92vw)"
    @close="$emit('close')"
  >
    <p class="contest-name">{{ contest.title }}</p>
    <el-radio-group v-model="mode" :disabled="loading" @change="resetMode">
      <el-radio-button label="paste">{{ $t('m.Contest_Roster_Paste') }}</el-radio-button>
      <el-radio-button label="excel">{{ $t('m.Contest_Roster_Excel') }}</el-radio-button>
    </el-radio-group>
    <div v-if="mode === 'paste'">
      <p>{{ $t('m.Contest_Roster_Paste_Hint') }}</p>
      <el-input v-model="numbers" type="textarea" :rows="6" :disabled="loading"
        :aria-label="$t('m.Contest_Roster_Paste')" @input="result = null" />
    </div>
    <div v-else>
      <p>{{ $t('m.Contest_Roster_Excel_Hint') }}</p>
      <el-upload
        action=""
        accept=".xlsx,.xls"
        :auto-upload="false"
        :disabled="loading"
        :file-list="files"
        :on-change="selectFile"
        :on-remove="clearFile"
      >
        <el-button slot="trigger" size="small" type="primary" icon="el-icon-folder-opened" :disabled="loading">
          {{ $t('m.Choose_File') }}
        </el-button>
      </el-upload>
    </div>

    <div v-if="result" class="import-result" role="status">
      <p>{{ $t('m.Contest_Roster_Result', result) }}</p>
      <template v-for="issue in issues">
        <details v-if="result[issue.field].length" :key="issue.field">
          <summary>{{ $t(issue.label) }} ({{ result[issue.field].length }})</summary>
          <p>{{ result[issue.field].join('、') }}</p>
        </details>
      </template>
    </div>
    <template slot="footer">
      <el-button :disabled="loading" @click="$emit('close')">{{ $t('m.Cancel') }}</el-button>
      <el-button type="primary" :loading="loading" :disabled="!canSubmit" @click="submit">
        {{ $t('m.Contest_Roster_Submit') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script>
import api from '@/common/api'

export default {
  name: 'ContestRosterImport',
  props: { contest: { type: Object, required: true } },
  data() {
    return {
      mode: 'paste',
      numbers: '',
      files: [],
      result: null,
      loading: false,
      issues: [
        { field: 'unmatched', label: 'm.Contest_Roster_Unmatched' },
        { field: 'ambiguous', label: 'm.Contest_Roster_Ambiguous' },
        { field: 'disabled', label: 'm.Contest_Roster_Disabled' },
        { field: 'restricted', label: 'm.Contest_Roster_Restricted' },
      ],
    }
  },
  computed: {
    canSubmit() {
      return this.mode === 'paste' ? Boolean(this.numbers.trim()) : this.files.length > 0
    },
  },
  methods: {
    resetMode() {
      this.clearFile()
    },
    clearFile() {
      this.files = []
      this.result = null
    },
    selectFile(file) {
      this.files = [file]
      this.result = null
    },
    async submit() {
      this.loading = true
      this.result = null
      try {
        const body = new FormData()
        body.append('cid', this.contest.id)
        if (this.mode === 'paste') {
          body.append('studentNumbers', this.numbers)
        } else {
          body.append('file', this.files[0].raw)
        }
        const { data: { data } } = await api.admin_importContestRoster(body)
        this.result = data
      } catch (error) {
        // The shared API client displays the server error.
      } finally {
        this.loading = false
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

.import-result {
  margin-top: 16px;
  overflow-wrap: anywhere;
}

.import-result details {
  margin-top: 8px;
}
</style>
