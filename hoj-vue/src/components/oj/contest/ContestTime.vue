<template>
  <el-row class="contest-time">
    <el-col :xs="24" :md="12">
      <p><i class="fa fa-hourglass-start" aria-hidden="true"></i>
        {{ $t('m.StartAt') }}：{{ start | localtime }}</p>
    </el-col>
    <el-col :xs="24" :md="12" class="right">
      <p><i class="fa fa-hourglass-end" aria-hidden="true"></i>
        {{ $t('m.EndAt') }}：{{ end | localtime }}</p>
    </el-col>
  </el-row>
</template>

<script>
export default {
  props: { start: [String, Number, Date], end: [String, Number, Date] }
}
</script>

<style scoped>
.contest-time { width: 100%; font-size: 16px; text-align: left; }
.right { text-align: right; }
@media (max-width: 991px) {
  .contest-time, .right { text-align: center; }
}
</style>
