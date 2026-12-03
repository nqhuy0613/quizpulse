/** Shared client state. Network data is always obtained from the server. */
export const app = {
  auth: { role: 'GUEST', authenticated: false, username: null },
  page: 'home', quizzes: [], stats: null, daily: [], history: [], historyDetail: null,
  session: null, room: null, self: null, selectedOption: null,
  lastRoundId: null, pendingRequest: null, socket: null, socketOnline: false,
  clockOffset: 0, chart: null, adminSets: [], adminQuestions: [],
  selectedSetId: null, editingSetId: null, editingQuestionId: null,
};
