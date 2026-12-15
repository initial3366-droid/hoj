<template>
  <div>
    <el-row :gutter="20" type="flex" class="home-top">
      <el-col
        :md="15"
        :sm="24"
      >
        <el-card class="welcome-card">
          <div
            slot="header"
            class="content-center"
          >
            <span class="panel-title home-title welcome-title">{{ $t('m.Welcome_to')
              }}{{ websiteConfig.shortName }}</span>
          </div>
          <el-carousel
            :interval="interval"
            height="var(--home-carousel-height)"
            class="img-carousel"
            arrow="always"
            indicator-position="outside"
          >
            <el-carousel-item
              v-for="(item, index) in carouselImgList"
              :key="index"
            >
              <el-image
                class="carousel-image"
                :src="item.url"
                fit="cover"
              >
                <div
                  slot="error"
                  class="image-slot"
                >
                  <i class="el-icon-picture-outline"></i>
                </div>
              </el-image>
            </el-carousel-item>
          </el-carousel>
        </el-card>
      </el-col>
      <el-col :md="9" :sm="24">
        <el-card class="weekly-rank">
          <h2 id="weekly-rank-title" slot="header" class="panel-title home-title weekly-rank-title">
            <i class="el-icon-s-data" aria-hidden="true"></i> {{ $t('m.Recent_7_Days_AC_Rank') }}
          </h2>
          <vxe-table
            border="inner"
            highlight-hover-row
            stripe
            auto-resize
            row-id="uid"
            role="region"
            aria-labelledby="weekly-rank-title"
            :loading="loading.recent7ACRankLoading"
            :empty-text="$t('m.No_Data')"
            :data="recentUserACRecord"
          >
            <vxe-table-column :title="$t('m.NavBar_Rank')" width="64" align="center">
              <template v-slot="{ rowIndex }">
                <span class="rank-position" :class="rankMedals[rowIndex]">{{ rowIndex + 1 }}</span>
              </template>
            </vxe-table-column>
            <vxe-table-column field="username" :title="$t('m.User')" min-width="110">
              <template v-slot="{ row }">
                <div class="rank-user">
                  <avatar
                    :username="row.nickname || row.username"
                    :size="32"
                    color="#fff"
                    :src="row.avatar"
                    class="rank-avatar"
                    aria-hidden="true"
                  />
                  <router-link
                    :to="{ name: 'UserHome', query: { uid: row.uid, username: row.username } }"
                    class="rank-name"
                    :class="{ 'has-title': row.titleName }"
                  >{{ row.nickname || row.username }}</router-link>
                  <el-tag v-if="row.titleName" size="mini" effect="dark" :color="row.titleColor" class="rank-user-title">
                    {{ row.titleName }}
                  </el-tag>
                </div>
              </template>
            </vxe-table-column>
            <vxe-table-column field="ac" :title="$t('m.Weekly_Rank_Solved')" width="80" align="right">
              <template v-slot="{ row }">
                <span class="rank-count" :class="{ 'rank-count-active': row.ac > 0 }">{{ row.ac }}</span>
              </template>
            </vxe-table-column>
          </vxe-table>
        </el-card>
      </el-col>
    </el-row>
    <el-row :gutter="20">
      <el-col :md="15" :sm="24">
        <Announcements class="card-top"></Announcements>
        <SubmissionStatistic class="card-top"></SubmissionStatistic>
        <el-card class="card-top">
          <div
            slot="header"
            class="clearfix"
          >
            <span class="panel-title home-title">
              <i class="el-icon-magic-stick"></i> {{
              $t('m.Latest_Problem')
            }}</span>
          </div>
          <vxe-table
            border="inner"
            highlight-hover-row
            stripe
            :loading="loading.recentUpdatedProblemsLoading"
            auto-resize
            :data="recentUpdatedProblems"
            @cell-click="goProblem"
          >
            <vxe-table-column
              field="problemId"
              :title="$t('m.Problem_ID')"
              min-width="100"
              show-overflow
              align="center"
            >
            </vxe-table-column>
            <vxe-table-column
              field="title"
              :title="$t('m.Title')"
              show-overflow
              min-width="130"
              align="center"
            >
            </vxe-table-column>
            <vxe-table-column
              field="gmtModified"
              :title="$t('m.Recent_Update')"
              show-overflow
              min-width="96"
              align="center"
            >
              <template v-slot="{ row }">
                <el-tooltip
                  :content="row.gmtModified | localtime"
                  placement="top"
                >
                  <span>{{ row.gmtModified | fromNow }}</span>
                </el-tooltip>
              </template>
            </vxe-table-column>

          </vxe-table>
        </el-card>
      </el-col>
      <el-col
        :md="9"
        :sm="24"
        class="card-top"
      >
        <template v-if="contests.length">
          <el-card>
            <div
              slot="header"
              class="clearfix title content-center"
            >
              <div class="home-title home-contest">
                <i class="el-icon-trophy"></i> {{ $t('m.Recent_Contest') }}
              </div>
            </div>
            <el-card
              shadow="hover"
              v-for="(contest, index) in contests"
              :key="index"
              class="contest-card"
              :class="
                contest.status == 0
                  ? 'contest-card-running'
                  : 'contest-card-schedule'
              "
            >
              <div
                slot="header"
                class="clearfix contest-header"
              >
                <a
                  class="contest-title"
                  @click="goContest(contest.id)"
                >{{
                  contest.title
                }}</a>
                <div class="contest-status">
                  <el-tag
                    effect="dark"
                    size="medium"
                    :color="CONTEST_STATUS_REVERSE[contest.status]['color']"
                  >
                    <i
                      class="fa fa-circle"
                      aria-hidden="true"
                    ></i>
                    {{
                      $t('m.' + CONTEST_STATUS_REVERSE[contest.status]['name'])
                    }}
                  </el-tag>
                </div>
              </div>
              <div class="contest-type-auth">
                <template v-if="contest.type == 0">
                  <el-button
                    :type="'primary'"
                    round
                    @click="goContestList(contest.type)"
                    size="mini"
                    style="margin-right: 10px;"
                  ><i class="fa fa-trophy"></i>
                    {{ contest.type | parseContestType }}
                  </el-button>
                </template>
                <template v-else>
                  <el-tooltip
                    :content="
                      $t('m.Contest_Rank') +
                        '：' +
                        (contest.oiRankScoreType == 'Recent'
                          ? $t(
                              'm.Based_on_The_Recent_Score_Submitted_Of_Each_Problem'
                            )
                          : $t(
                              'm.Based_on_The_Highest_Score_Submitted_For_Each_Problem'
                            ))
                    "
                    placement="top"
                  >
                    <el-button
                      :type="'warning'"
                      round
                      @click="goContestList(contest.type)"
                      size="mini"
                      style="margin-right: 10px;"
                    ><i class="fa fa-trophy"></i>
                      {{ contest.type | parseContestType }}
                    </el-button>
                  </el-tooltip>
                </template>
                <el-tooltip
                  :content="$t('m.' + CONTEST_TYPE_REVERSE[contest.auth].tips)"
                  placement="top"
                  effect="light"
                >
                  <el-tag
                    :type="CONTEST_TYPE_REVERSE[contest.auth]['color']"
                    size="medium"
                    effect="plain"
                  >
                    {{ $t('m.' + CONTEST_TYPE_REVERSE[contest.auth]['name']) }}
                  </el-tag>
                </el-tooltip>
              </div>
              <ul class="contest-info">
                <li>
                  <el-button
                    type="primary"
                    round
                    size="mini"
                    style="margin-top: 4px;"
                  ><i class="fa fa-calendar"></i>
                    {{
                      contest.startTime | localtime((format = 'MM-DD HH:mm'))
                    }}
                  </el-button>
                </li>
                <li>
                  <el-button
                    type="success"
                    round
                    size="mini"
                    style="margin-top: 4px;"
                  ><i class="fa fa-clock-o"></i>
                    {{ getDuration(contest.startTime, contest.endTime) }}
                  </el-button>
                </li>
                <li>
                  <el-button
                    size="mini"
                    round
                    plain
                    v-if="contest.count != null"
                  >
                    <i
                      class="el-icon-user-solid"
                      style="color:rgb(48, 145, 242);"
                    ></i>x{{ contest.count }}
                  </el-button>
                </li>
              </ul>
            </el-card>
          </el-card>
        </template>
        <TeamAwards :class="{ 'card-top': contests.length }" />
      </el-col>
    </el-row>
  </div>
</template>

<script>
import time from "@/common/time";
import api from "@/common/api";
import {
  CONTEST_STATUS_REVERSE,
  CONTEST_TYPE_REVERSE,
} from "@/common/constants";
import { mapState, mapGetters } from "vuex";
import Avatar from "vue-avatar";
import myMessage from "@/common/message";
import TeamAwards from "@/components/oj/home/TeamAwards.vue";
const Announcements = () => import("@/components/oj/common/Announcements.vue");
const SubmissionStatistic = () =>
  import("@/components/oj/home/SubmissionStatistic.vue");
export default {
  name: "home",
  components: {
    Announcements,
    SubmissionStatistic,
    TeamAwards,
    Avatar,
  },
  data() {
    return {
      interval: 5000,
      recentUpdatedProblems: [],
      recentUserACRecord: [],
      rankMedals: ['rank-gold', 'rank-silver', 'rank-bronze'],
      CONTEST_STATUS_REVERSE: {},
      CONTEST_TYPE_REVERSE: {},
      contests: [],
      loading: {
        recent7ACRankLoading: false,
        recentUpdatedProblemsLoading: false,
        recentContests: false,
      },
      carouselImgList: [
        {
          url:  require('@/assets/home1.jpeg'),
        },
      ],
    };
  },
  mounted() {
    this.CONTEST_STATUS_REVERSE = Object.assign({}, CONTEST_STATUS_REVERSE);
    this.CONTEST_TYPE_REVERSE = Object.assign({}, CONTEST_TYPE_REVERSE);
    this.getHomeCarousel();
    this.getRecentContests();
    this.getRecent7ACRank();
    this.getRecentUpdatedProblemList();
  },
  methods: {
    getHomeCarousel() {
      api.getHomeCarousel().then((res) => {
        if (res.data.data != null && res.data.data.length > 0) {
          this.carouselImgList = res.data.data;
        }
      });
    },

    getRecentContests() {
      this.loading.recentContests = true;
      api.getRecentContests().then(
        (res) => {
          this.contests = res.data.data;
          this.loading.recentContests = false;
        },
        (err) => {
          this.loading.recentContests = false;
        }
      );
    },
    getRecentUpdatedProblemList() {
      this.loading.recentUpdatedProblemsLoading = true;
      api.getRecentUpdatedProblemList().then(
        (res) => {
          this.recentUpdatedProblems = res.data.data;
          this.loading.recentUpdatedProblemsLoading = false;
        },
        (err) => {
          this.loading.recentUpdatedProblemsLoading = false;
        }
      );
    },
    getRecent7ACRank() {
      this.loading.recent7ACRankLoading = true;
      api.getRecent7ACRank().then(
        (res) => {
          this.recentUserACRecord = res.data.data;
          this.loading.recent7ACRankLoading = false;
        },
        (err) => {
          this.loading.recent7ACRankLoading = false;
        }
      );
    },
    goContest(cid) {
      if (!this.isAuthenticated) {
        myMessage.warning(this.$i18n.t("m.Please_login_first"));
        this.$store.dispatch("changeModalStatus", { visible: true });
      } else {
        this.$router.push({
          name: "ContestDetails",
          params: { contestID: cid },
        });
      }
    },
    goContestList(type) {
      this.$router.push({
        name: "ContestList",
        query: {
          type,
        },
      });
    },
    goProblem(event) {
      this.$router.push({
        name: "ProblemDetails",
        params: {
          problemID: event.row.problemId,
        },
      });
    },
    getDuration(startTime, endTime) {
      return time.formatSpecificDuration(startTime, endTime);
    },
  },
  computed: {
    ...mapState(["websiteConfig"]),
    ...mapGetters(["isAuthenticated"]),
  },
};
</script>
<style>
.contest-card-running {
  border-color: rgb(25, 190, 107);
}
.contest-card-schedule {
  border-color: #f90;
}
</style>
<style scoped>
/deep/.el-card__header {
  padding: 0.6rem 1.25rem !important;
}
.card-top {
  margin-top: 20px;
}
.home-contest {
  text-align: left;
  font-size: 21px;
  font-weight: 500;
  line-height: 30px;
}
.el-carousel__item h3 {
  color: #475669;
  font-size: 14px;
  opacity: 0.75;
  line-height: 200px;
  margin: 0;
}

.contest-card {
  margin-bottom: 20px;
}
.contest-title {
  font-size: 1.15rem;
  font-weight: 600;
}
.contest-type-auth {
  text-align: center;
  margin-top: -10px;
  margin-bottom: 5px;
}
ul,
li {
  padding: 0;
  margin: 0;
  list-style: none;
}
.contest-info {
  text-align: center;
}
.contest-info li {
  display: inline-block;
  padding-right: 10px;
}

/deep/.contest-card-running .el-card__header {
  border-color: rgb(25, 190, 107);
  background-color: rgba(94, 185, 94, 0.15);
}
.contest-card-running .contest-title {
  color: #5eb95e;
}

/deep/.contest-card-schedule .el-card__header {
  border-color: #f90;
  background-color: rgba(243, 123, 29, 0.15);
}

.contest-card-schedule .contest-title {
  color: #f37b1d;
}

.content-center {
  text-align: center;
}
.clearfix:before,
.clearfix:after {
  display: table;
  content: "";
}
.clearfix:after {
  clear: both;
}
.welcome-title {
  font-weight: 600;
  font-size: 25px;
  font-family: "Raleway";
}
.contest-status {
  float: right;
}
.img-carousel {
  --home-carousel-height: 540px;
}
.carousel-image {
  display: block;
  width: 100%;
  height: 100%;
}

@media screen and (max-width: 768px) {
  .contest-status {
    text-align: center;
    float: none;
    margin-top: 5px;
  }
  .contest-header {
    text-align: center;
  }
  .img-carousel {
    --home-carousel-height: 260px;
  }
}
.title .el-link {
  font-size: 21px;
  font-weight: 500;
  color: #444;
}
.clearfix h2 {
  color: #409eff;
}
.el-link.el-link--default:hover {
  color: #409eff;
  transition: all 0.28s ease;
}
.contest .content-info {
  padding: 0 70px 40px 70px;
}
.contest .contest-description {
  margin-top: 25px;
}
.home-top {
  flex-wrap: wrap;
}
@media (min-width: 992px) {
  .home-top > .el-col {
    display: flex;
    min-width: 0;
  }
  .welcome-card,
  .weekly-rank {
    width: 100%;
  }
}
@media (max-width: 991px) {
  .home-top > .el-col + .el-col {
    margin-top: 20px;
  }
}

.weekly-rank-title {
  margin: 0;
  padding: 0;
}

.rank-position,
.rank-count {
  display: inline-block;
  min-width: 32px;
  padding: 4px 8px;
  border-radius: 8px;
  background: #f2f3f5;
  color: #606266;
  text-align: center;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.rank-position.rank-gold { background: #fdf2cc; color: #765200; }
.rank-position.rank-silver { background: #e9eef4; color: #45566a; }
.rank-position.rank-bronze { background: #fae9df; color: #87471f; }
.rank-count-active { background: #eaf4ff; color: #1d65aa; }

.rank-user {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rank-avatar { flex: 0 0 auto; }

.rank-name {
  display: block;
  min-width: 0;
  color: #1d65aa;
  font-weight: 600;
  overflow-wrap: anywhere;
}

.rank-name.has-title {
  flex: 0 0 auto;
  max-width: calc(100% - 94px);
}

.rank-name:hover,
.rank-name:focus-visible { text-decoration: underline; }

.rank-user-title {
  min-width: 0;
  height: auto;
  white-space: normal;
  overflow-wrap: anywhere;
}

@media screen and (min-width: 1050px) {
  /deep/ .vxe-table--body-wrapper {
    overflow-x: hidden !important;
  }
}
/deep/.el-image {
  height: 100%;
  width: 100%;
}
</style>
