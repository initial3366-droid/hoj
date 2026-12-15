import api from '@/common/api'
import { mapGetters, mapState } from 'vuex'
import { CONTEST_STATUS, buildContestRankConcernedKey } from '@/common/constants'
import storage from '@/common/storage';
export default {
  data() {
    return { loadingRank: false, rankRequest: 0, rankPending: false }
  },
  watch: {
    isContainsAfterContestJudge () {
      this.$store.dispatch('getContestProblems').catch(() => {})
      this.getContestRankData(this.page)
    }
  },
  methods: {
    initConcernedList(){
      let key = buildContestRankConcernedKey(this.$route.params.contestID);
      this.concernedList = storage.get(key) || [];
    },
    getContestRankData (page = 1, refresh = false) {
      const request = ++this.rankRequest
      let data = {
        currentPage:page,
        limit: this.limit,
        cid: this.$route.params.contestID,
        forceRefresh: this.forceUpdate ? true: false,
        removeStar: !this.showStarUser,
        concernedList:this.concernedList,
        keyword: this.keyword == null? null: this.keyword.trim(),
        containsEnd: this.isContainsAfterContestJudge,
      }
      this.rankPending = true
      if (!refresh) this.loadingRank = true
      return api.getContestRank(data).then(({ data: { data: rank } }) => {
        if (request !== this.rankRequest || data.cid !== this.$route.params.contestID) return
        this.total = rank.total
        this.applyToTable(rank.records)
        if (page === 1) {
          this.applyToChart(rank.records)
        }
      }, () => {
        // The API client displays request errors.
      }).finally(() => {
        if (request !== this.rankRequest) return
        this.rankPending = false
        this.loadingRank = false
      })
    },
    handleAutoRefresh (status) {
      clearInterval(this.refreshFunc)
      if (status) {
        this.refreshFunc = setInterval(() => {
          if (this.rankPending) return
          this.$store.dispatch('getContestProblems').catch(() => {});
          this.getContestRankData(this.page, true);
        }, 10000)
      }
    },
    updateConcernedList(uid, isConcerned){
      if(isConcerned){
        this.concernedList.push(uid);
      }else{
        var index = this.concernedList.indexOf(uid);
        if (index > -1) {
        this.concernedList.splice(index, 1);
        }
      }
      let key = buildContestRankConcernedKey(this.contestID);
      storage.set(key, this.concernedList);
      this.getContestRankData(this.page, true);
    },
    getRankShowName(rankShowName, username){
      let finalShowName = rankShowName;
      if(rankShowName == null || rankShowName == '' || rankShowName.trim().length == 0){
        finalShowName = username;
      }
      return finalShowName;
    }
  },
  computed: {
    ...mapGetters(['isContestAdmin','userInfo', "isContainsAfterContestJudge"]),
    ...mapState({
      'contest': state => state.contest.contest,
      'contestProblems': state => state.contest.contestProblems
    }),
    showChart: {
      get () {
        return this.$store.state.contest.itemVisible.chart
      },
      set (value) {
        this.$store.commit('changeContestItemVisible', {chart: value})
      }
    },
    showStarUser:{
      get () {
        return !this.$store.state.contest.removeStar
      },
      set (value) {
        this.$store.commit('changeRankRemoveStar', {value: !value})
      }
    },
    showTable: {
      get () {
        return this.$store.state.contest.itemVisible.table
      },
      set (value) {
        this.$store.commit('changeContestItemVisible', {table: value})
      }
    },
    forceUpdate: {
      get () {
        return this.$store.state.contest.forceUpdate
      },
      set (value) {
        this.$store.commit('changeRankForceUpdate', {value: value})
      }
    },
    concernedList:{
      get () {
        return this.$store.state.contest.concernedList
      },
      set (value) {
        this.$store.commit('changeConcernedList', {value: value})
      }
    },
    refreshDisabled () {
      return this.contest.status == CONTEST_STATUS.ENDED
    }
  },
  beforeDestroy () {
    this.rankRequest++
    clearInterval(this.refreshFunc)
  }
}
