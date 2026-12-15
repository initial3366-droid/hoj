<template>
  <div>
    <component v-if="currentView" :is="currentView"></component>
  </div>
</template>

<script>
import { mapGetters } from 'vuex';
import { RULE_TYPE } from '@/common/constants';
const ACMContestRank = () => import('./ACMContestRank.vue');
const OIContestRank = () => import('./OIContestRank.vue');

export default {
  name: 'contest-rank',
  components: {
    ACMContestRank,
    OIContestRank,
  },
  beforeCreate() {
    if (this.$store.state.contest.contestProblems.length === 0) {
      this.$store.dispatch('getContestProblems').catch(() => {});
    }
  },
  computed: {
    ...mapGetters(['contestRuleType']),
    currentView() {
      if (this.contestRuleType == null) {
        return null;
      }
      return this.contestRuleType === RULE_TYPE.ACM
        ? 'ACMContestRank'
        : 'OIContestRank';
    },
  },
  beforeRouteLeave(to, from, next) {
    this.$store.commit('changeContestItemVisible', { menu: true });
    next();
  },
};
</script>
<style></style>
