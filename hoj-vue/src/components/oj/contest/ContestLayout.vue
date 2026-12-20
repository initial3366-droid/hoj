<template>
  <div class="contest-body">
    <el-row>
      <el-col :span="24">
        <el-card shadow>
          <div class="contest-title">
            <span class="panel-title">{{ title }}</span>
          </div>
          <slot name="summary" />
        </el-card>
      </el-col>
    </el-row>
    <div class="sub-menu">
      <slot />
    </div>
  </div>
</template>

<script>
export default {
  props: { title: String }
}
</script>

<style scoped>
.contest-title { text-align: center; }
.panel-title { font-size: 1.5rem !important; font-weight: 500; }
.sub-menu { margin-top: 15px; }
/deep/ .el-card__header { border-bottom: 0; padding-bottom: 0; }
/deep/ .el-tabs__nav-wrap { background: #fff; border-radius: 3px; }
/deep/ .el-tabs--top .el-tabs__item.is-top:nth-child(2) { padding-left: 20px; }
</style>
