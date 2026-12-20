<template>
  <div class="problem-tags">
    <el-tag v-for="tag in tags" :key="tag.id" size="small" effect="plain">
      {{ tag.name }}
    </el-tag>
    <span v-if="!tags.length">{{ $t('m.No_tag') }}</span>
  </div>
</template>

<script>
export default {
  props: { tags: { type: Array, required: true } }
}
</script>

<style scoped>
.problem-tags { display: flex; flex-wrap: wrap; gap: 6px; color: #909399; font-size: 13px; }
</style>
