<template>
  <div class="accordion">
    <header>
      <span class="title">{{ title }}</span>
      <span class="header_right">
        <slot name="header"></slot>
      </span>
    </header>
    <div class="body" v-show="isOpen">
      <slot></slot>
    </div>
    <footer @click="changeVisible">
      <i
        :class="{ rotate: !isOpen }"
        class="el-icon-caret-top"
        style="color:#2d8cf0"
      ></i>
    </footer>
  </div>
</template>

<script>
export default {
  name: 'Accordion',
  props: {
    title: {
      type: String,
      required: true,
    },
    isOpen: {
      type: Boolean,
      required: false,
      default: true,
    },
    index: {
      type: Number,
      required: false,
    },
  },
  methods: {
    changeVisible() {
      this.isOpen = !this.isOpen;
      this.$emit('changeVisible', this.index, this.isOpen);
    },
  },
};
</script>

<style scoped>
.accordion {
  box-shadow: 0 1px 2px 0 rgb(34 36 38 / 15%), 0 0 0 1px rgb(34 36 38 / 15%);
}
.accordion header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px 16px;
  min-height: 50px;
  box-sizing: border-box;
  padding: 9px 14px;
}
.title {
  font-size: 16px;
  line-height: 1.5;
  font-weight: bolder;
}
.header_right {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  min-width: 0;
  line-height: 1.5;
}
.header_right /deep/ .el-radio-group {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 16px;
  min-width: 0;
}
.header_right /deep/ .el-radio {
  margin-right: 0;
}
.header_right /deep/ .el-button {
  flex-shrink: 0;
}

.body {
  background-color: #f9fafc;
  border-top: 1px solid rgb(34 36 38 / 15%);
  clear: both;
  overflow: hidden;
  padding: 15px 10px;
}
footer {
  border-top: 1px solid rgb(34 36 38 / 15%);
  height: 36px;
  box-sizing: border-box;
  background-color: #fff;
  border-bottom-left-radius: 4px;
  border-bottom-right-radius: 4px;
  text-align: center;
  margin-top: -1px;
  color: #d3dce6;
  cursor: pointer;
  transition: 0.2s;
}
footer:hover {
  background-color: #ebeef5;
}
.rotate {
  transform: rotate(180deg);
}
</style>
