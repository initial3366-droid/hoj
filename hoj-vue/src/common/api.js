import home from './api/home'
import auth from './api/auth'
import problem from './api/problem'
import submission from './api/submission'
import training from './api/training'
import contest from './api/contest'
import profile from './api/profile'
import discussion from './api/discussion'
import group from './api/group'
import groupProblem from './api/groupProblem'
import groupTraining from './api/groupTraining'
import groupContest from './api/groupContest'
import groupDiscussion from './api/groupDiscussion'
import message from './api/message'
import adminGeneral from './api/adminGeneral'
import adminProblem from './api/adminProblem'
import adminTraining from './api/adminTraining'
import adminContest from './api/adminContest'
import adminDiscussion from './api/adminDiscussion'

// Preserve the public API used by existing pages.
export default {
  ...home,
  ...auth,
  ...problem,
  ...submission,
  ...training,
  ...contest,
  ...profile,
  ...discussion,
  ...group,
  ...groupProblem,
  ...groupTraining,
  ...groupContest,
  ...groupDiscussion,
  ...message,
  ...adminGeneral,
  ...adminProblem,
  ...adminTraining,
  ...adminContest,
  ...adminDiscussion,
}
