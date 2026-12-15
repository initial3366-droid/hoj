<template>
  <el-row type="flex" justify="space-around">
    <el-col :span="24">
      <el-card>
        <div slot="header" class="rank-header">
          <span class="panel-title">{{ $t('m.ACM_Ranklist') }}</span>
          <el-input
            class="rank-search"
            :placeholder="$t('m.Rank_Search_Placeholder')"
            v-model="searchUser"
            @keyup.enter.native="getRankData(1)"
          >
            <el-button
              slot="append"
              icon="el-icon-search"
              class="search-btn"
              :aria-label="$t('m.Search')"
              @click="getRankData(1)"
            ></el-button>
          </el-input>
        </div>
        <vxe-table
          :data="dataRank"
          :loading="loadingTable"
          align="center"
          highlight-hover-row
          :seq-config="{ seqMethod }"
          auto-resize
          style="font-weight: 500;"
        >
          <vxe-table-column type="seq" min-width="50"></vxe-table-column>
          <vxe-table-column
            field="username"
            :title="$t('m.User')"
            min-width="200"
            show-overflow
            align="left"
          >
            <template v-slot="{ row }">
              <avatar
                :username="row.username"
                :inline="true"
                :size="25"
                color="#FFF"
                :src="row.avatar"
                class="user-avatar"
              ></avatar>
              <a
                @click="getInfoByUsername(row.uid, row.username)"
                style="color:#2d8cf0;"
                >{{ row.username }}</a
              >
              <span style="margin-left:2px" v-if="row.titleName">
                <el-tag effect="dark" size="small" :color="row.titleColor">
                  {{ row.titleName }}
                </el-tag>
              </span>
            </template>
          </vxe-table-column>
          <vxe-table-column
            field="nickname"
            :title="$t('m.Nickname')"
            width="160"
          >
            <template v-slot="{ row }">
              <el-tag
                effect="plain"
                size="small"
                v-if="row.nickname"
                :type="nicknameColor(row.nickname)"
              >
                {{ row.nickname }}
              </el-tag>
            </template>
          </vxe-table-column>
          <vxe-table-column field="ac" :title="$t('m.AC')" min-width="80">
            <template v-slot="{ row }">
              <span>
                <a
                  @click="goUserACStatus(row.username)"
                  style="color:rgb(87, 163, 243);"
                  >{{ row.ac }}</a
                >
              </span>
            </template>
          </vxe-table-column>
          <vxe-table-column :title="$t('m.Total')" min-width="100" field="total">
          </vxe-table-column>
          <vxe-table-column :title="$t('m.Rating')" min-width="80">
            <template v-slot="{ row }">
              <span>{{ getACRate(row.ac, row.total) }}</span>
            </template>
          </vxe-table-column>
          <vxe-table-column
            field="signature"
            :title="$t('m.Signature')"
            min-width="300"
            show-overflow="ellipsis"
            align="left"
          >
            <template v-slot="{ row }">
              <span v-katex class="rank-signature-body" v-if="row.signature">{{
                row.signature
              }}</span>
            </template>
          </vxe-table-column>
        </vxe-table>

        <Pagination
          :total="total"
          :page-size.sync="limit"
          :current="page"
          :disabled="loadingTable"
          @on-change="getRankData"
          show-sizer
          @on-page-size-change="getRankData(1)"
          :layout="'prev, pager, next, sizes'"
        ></Pagination>
      </el-card>
      <el-card v-if="options.xAxis[0].data.length" class="rank-chart-card">
        <ECharts :options="options" autoresize class="rank-chart"></ECharts>
      </el-card>
    </el-col>
  </el-row>
</template>

<script>
import api from '@/common/api';
import utils from '@/common/utils';
import { RULE_TYPE } from '@/common/constants';
import { mapGetters } from 'vuex';
import Avatar from 'vue-avatar';
const Pagination = () => import('@/components/oj/common/Pagination');
export default {
  name: 'acm-rank',
  components: {
    Pagination,
    Avatar,
  },
  data() {
    return {
      page: 1,
      limit: 30,
      total: 0,
      searchUser: null,
      loadingTable: false,
      screenWidth: 768,
      dataRank: [],
      options: {
        tooltip: {
          trigger: 'axis',
        },
        legend: {},
        grid: {
          x: '3%',
          x2: '3%',
          left: '8%',
          right: '8%',
        },
        toolbox: {
          show: true,
          feature: {
            dataView: { show: true, readOnly: true },
            magicType: { show: true, type: ['line', 'bar', 'stack'] },
            saveAsImage: { show: true },
          },
          right: '8%',
          top: '5%',
        },
        calculable: true,
        xAxis: [
          {
            type: 'category',
            data: [],
            axisLabel: {
              interval: 0,
              showMinLabel: true,
              showMaxLabel: true,
              align: 'center',
              formatter: (value, index) => {
                if (this.screenWidth < 768) {
                  if (this.isAuthenticated && this.userInfo.username == value) {
                    return utils.breakLongWords(value, 14);
                  } else {
                    return '';
                  }
                } else {
                  return utils.breakLongWords(value, 14);
                }
              },
            },
          },
        ],
        yAxis: [
          {
            type: 'value',
            axisLabel: {
              rotate: 50,
              textStyle: {
                fontSize: '12em',
              },
            },
          },
        ],
        series: [
          {
            name: this.$i18n.t('m.AC'),
            type: 'bar',
            data: [],
            itemStyle: {
              color: '#91c7ae',
            },
            markPoint: {
              data: [{ type: 'max', name: 'max' }],
            },
          },
          {
            name: this.$i18n.t('m.Total'),
            type: 'bar',
            data: [],
            itemStyle: {
              color: '#6ab0b8',
            },
            markPoint: {
              data: [{ type: 'max', name: 'max' }],
            },
          },
        ],
      },
    };
  },
  created() {
    this.screenWidth = window.screen.width;
    const that = this;
    window.onresize = () => {
      return (() => {
        that.screenWidth = document.documentElement.clientWidth;
      })();
    };
  },
  mounted() {
    this.getRankData(1);
  },
  methods: {
    async getRankData(page) {
      this.loadingTable = true;
      try {
        const { data: { data } } = await api.getUserRank(page, this.limit, RULE_TYPE.ACM, this.searchUser);
        this.page = page;
        this.total = data.total;
        this.dataRank = data.records;
        if (page === 1) {
          this.changeCharts(data.records.slice(0, 10));
        }
      } catch (error) {
        // The API client displays request errors.
      } finally {
        this.loadingTable = false;
      }
    },
    seqMethod({ rowIndex }) {
      return this.limit * (this.page - 1) + rowIndex + 1;
    },
    changeCharts(rankData) {
      let [usernames, acData, totalData] = [[], [], []];
      rankData.forEach((ele) => {
        usernames.push(ele.username);
        acData.push(ele.ac);
        totalData.push(ele.total);
      });
      this.options.xAxis[0].data = usernames;
      this.options.series[0].data = acData;
      this.options.series[1].data = totalData;
    },
    getInfoByUsername(uid, username) {
      this.$router.push({
        path: '/user-home',
        query: { uid, username },
      });
    },
    goUserACStatus(username) {
      this.$router.push({
        path: '/status',
        query: { username, status: 0 },
      });
    },
    getACRate(ac, total) {
      return utils.getACRate(ac, total);
    },
    nicknameColor(nickname) {
      let typeArr = ['', 'success', 'info', 'danger', 'warning'];
      let index = nickname.length % 5;
      return typeArr[index];
    },
  },
  computed: {
    ...mapGetters(['isAuthenticated', 'userInfo']),
  },
};
</script>

<style scoped>
.rank-header {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.rank-header .panel-title {
  padding: 0;
}
.rank-search {
  width: 320px;
  max-width: 100%;
}
.rank-chart-card {
  margin-top: 16px;
}
.rank-chart {
  width: 100%;
  height: 320px;
}
@media (max-width: 768px) {
  .rank-chart {
    height: 260px;
  }
}
</style>
<style>
.rank-signature-body img {
  height: 50px !important;
  width: 50px !important;
}
.rank-signature-body p {
  margin: 0;
  padding: 0;
}
.user-avatar {
  margin-right: 5px !important;
  vertical-align: middle;
}
.search-btn {
  color: #fff !important;
  background-color: #409eff !important;
  border-color: #409eff !important;
}
</style>
