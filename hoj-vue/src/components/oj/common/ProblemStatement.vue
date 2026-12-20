<template>
  <div class="problem-statement">
    <el-row class="limits">
      <el-col :xs="24" :sm="12">
        <i class="fa fa-clock-o"></i> {{ $t('m.Time_Limit') }} {{ problem.timeLimit }} ms
      </el-col>
      <el-col :xs="24" :sm="12" class="right">
        <i class="el-icon-cpu"></i> {{ $t('m.Memory_Limit') }} {{ problem.memoryLimit }} MB
      </el-col>
    </el-row>
    <p v-if="problem.isFileIO" class="file-io">
      <el-tag type="warning">{{ $t('m.File_IO') }}</el-tag>
      {{ $t('m.Input_File') }} <code>{{ problem.ioReadFileName }}</code>
      {{ $t('m.Output_File') }} <code>{{ problem.ioWriteFileName }}</code>
    </p>
    <Markdown :content="problem.description" />
    <template v-for="field in ['input', 'output']">
      <div v-if="problem[field]" :key="field">
        <h3>{{ $t(field === 'input' ? 'm.Input' : 'm.Output') }}</h3>
        <Markdown :content="problem[field]" />
      </div>
    </template>
    <div v-for="(sample, i) in examples" :key="i" class="sample">
      <div><h3>{{ $t('m.Sample_Input') }} {{ i + 1 }}</h3><pre>{{ sample.input }}</pre></div>
      <div><h3>{{ $t('m.Sample_Output') }} {{ i + 1 }}</h3><pre>{{ sample.output }}</pre></div>
    </div>
    <template v-if="problem.hint">
      <h3>{{ $t('m.Hint') }}</h3>
      <Markdown :content="problem.hint" />
    </template>
  </div>
</template>

<script>
import Markdown from './Markdown'

export default {
  components: { Markdown },
  props: {
    problem: { type: Object, required: true },
    examples: { type: Array, default: () => [] }
  }
}
</script>

<style scoped>
.limits { font-size: 14px; margin-bottom: 18px; line-height: 2; color: #606266; }
.right { text-align: right; }
.sample { display: grid; grid-template-columns: 1fr 1fr; gap: 18px; }
.sample > div { min-width: 0; }
h3 { font-size: 16px; margin: 24px 0 10px; }
pre { background: #f5f7fa; padding: 12px; border-radius: 4px; overflow: auto; margin: 0; }
@media (max-width: 767px) {
  .sample { display: block; }
  .limits, .limits .right { text-align: center; }
}
</style>
