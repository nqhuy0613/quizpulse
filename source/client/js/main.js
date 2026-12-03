import { api, setCsrfToken } from './core/api.js';
import { app } from './core/state.js';
import { esc, fmt, icon, tag } from './core/ui.js';
import { toast, confirmAction } from './components/feedback.js';
import { RoomSocket } from './services/room-socket.js';
import { renderHome } from './pages/home.js';
import { renderRoom } from './pages/room.js';
import { renderHistory, paintChart } from './pages/history.js';
import { renderAdmin } from './pages/admin.js';
import { renderAuth } from './pages/auth.js';
import { renderStatistics } from './pages/stats.js';

const root = document.getElementById('app');
const LABELS = {
  home:'Trang chủ', room:'Phòng chơi', history:'Lịch sử của tôi',
  admin:'Ngân hàng câu hỏi', stats:'Thống kê', login:'Đăng nhập', register:'Đăng ký',
};

function report(error) {
  toast(error?.message || 'Đã xảy ra lỗi.', true);
  console.error('[QuizPulse]', error);
}

async function loadAuth() {
  const response = await api('/auth/session');
  app.auth = response;
  setCsrfToken(response.csrfToken);
  render();
}

function updateNavigation() {
  const isUser = !!app.auth.authenticated;
  const isAdmin = app.auth.role === 'ADMIN';
  document.querySelectorAll('[data-role="user"]').forEach(el => { el.hidden = !isUser; });
  document.querySelectorAll('[data-role="admin"]').forEach(el => { el.hidden = !isAdmin; });
  document.querySelectorAll('[data-role="guest"]').forEach(el => { el.hidden = isUser; });
  document.querySelectorAll('[data-room-menu]').forEach(el => { el.hidden = !app.session; });
  document.getElementById('current-page-label').textContent = LABELS[app.page] || 'Trang chủ';
  document.getElementById('profile-label').textContent = isUser ? app.auth.username : 'Khách';
  document.querySelectorAll('[data-nav]').forEach(el => el.classList.toggle('active',el.dataset.nav===app.page));
  const badge = document.getElementById('connection-indicator');
  badge.className = app.session && !app.socketOnline ? 'connection-pill offline' : 'connection-pill';
  badge.innerHTML = `<span class="pill-dot"></span> ${app.session ? (app.socketOnline?'Đã kết nối':'Đang kết nối lại') : 'Sẵn sàng'}`;
}

function navigate(page, scroll=true) {
  if (page === 'room' && !app.session) page = 'home';
  if (['history'].includes(page) && !app.auth.authenticated) page = 'login';
  if (['admin','stats'].includes(page) && app.auth.role !== 'ADMIN') page = 'home';
  if (['login','register'].includes(page) && app.auth.authenticated) page = 'home';
  app.page = page;
  document.getElementById('sidebar').classList.remove('open');
  render();
  if (scroll) window.scrollTo({top:0,behavior:'smooth'});
  if (page === 'history') loadHistory().catch(report);
  if (page === 'admin') loadAdmin().catch(report);
  if (page === 'stats') loadStatistics().catch(report);
}

function render() {
  if (app.chart) { app.chart.destroy(); app.chart = null; }
  updateNavigation();
  switch (app.page) {
    case 'home': root.innerHTML = renderHome(); break;
    case 'room': root.innerHTML = renderRoom(); break;
    case 'history': root.innerHTML = renderHistory(); paintChart(); break;
    case 'admin': root.innerHTML = renderAdmin(); break;
    case 'stats': root.innerHTML = renderStatistics(); break;
    case 'login': case 'register': root.innerHTML = renderAuth(app.page); break;
    default: root.innerHTML = renderHome();
  }
  updateTimer();
}

async function refreshHome() {
  app.quizzes = await api('/quizzes');
  if (app.page === 'home') render();
}

async function loadHistory() {
  if (!app.auth.authenticated) return;
  const [stats, history, daily] = await Promise.all([
    api('/me/stats'), api('/me/history'), api('/me/stats/daily'),
  ]);
  app.stats = stats; app.history = history; app.daily = daily;
  if (app.page === 'history') render();
}

async function loadStatistics() {
  if (app.auth.role !== 'ADMIN') return;
  [app.globalStats, app.globalHistory] = await Promise.all([
    api('/admin/stats'), api('/admin/history'),
  ]);
  if (app.page === 'stats') render();
}

async function loadAdmin() {
  if (app.auth.role !== 'ADMIN') return;
  app.adminSets = await api('/admin/quizzes');
  if (!app.selectedSetId || !app.adminSets.some(set => set.id === app.selectedSetId))
    app.selectedSetId = app.adminSets[0]?.id ?? null;
  await loadAdminQuestions();
  if (app.page === 'admin') render();
}
async function loadAdminQuestions() {
  app.adminQuestions = app.selectedSetId ?
    await api(`/admin/quizzes/${app.selectedSetId}/questions`) : [];
}

async function syncClock() {
  try {
    const started = Date.now();
    const data = await api('/time');
    app.clockOffset = data.serverNow - (started+Date.now())/2;
  } catch (error) { console.warn('Không đồng bộ được đồng hồ',error); }
}

function persistSession(receipt) {
  app.session = receipt; app.room = null; app.self = null;
  app.selectedOption = null; app.pendingRequest = null; app.lastRoundId = null;
  // Intentionally no token in Web Storage. Server resolves the browser/account session.
}

async function clearRoom() {
  const socket = app.socket;
  app.socket = null; app.socketOnline = false; app.session = null;
  app.offlineSince = null;
  app.room = null; app.self = null; app.selectedOption = null;
  app.pendingRequest = null; app.lastRoundId = null;
  if (socket) await socket.disconnect().catch(console.warn);
  updateNavigation();
}

async function fetchPersonalSnapshot() {
  if (!app.session) return;
  const state = await api(`/rooms/${encodeURIComponent(app.session.roomCode)}/state`, {
    token:app.session.playerToken,
  });
  applySnapshot(state);
}

function applySnapshot(next) {
  if (!app.session || !next) return;
  if (app.room && Number(next.stateVersion) < Number(app.room.stateVersion)) return;
  if (app.lastRoundId !== next.roundId) {
    app.selectedOption = null; app.pendingRequest = null;
  }
  app.lastRoundId = next.roundId;
  if (next.self) {
    app.self = next.self;
    if (next.self.selectedOption !== undefined) app.selectedOption = next.self.selectedOption;
  }
  app.room = next;
  app.session.host = next.hostId === app.session.playerId;
  const me = next.players.find(p => p.id === app.session.playerId);
  if (me?.answered && app.pendingRequest && app.selectedOption === null) {
    app.selectedOption = app.pendingRequest.option;
    app.pendingRequest = null;
  }
  if (app.page === 'room') render();
}

async function restoreRoom() {
  if (!app.session) return;
  try { await fetchPersonalSnapshot(); }
  catch (error) {
    if (['FORBIDDEN','NOT_FOUND','403','404'].includes(error.code)) {
      await clearRoom(); navigate('home'); toast('Phiên chơi đã kết thúc hoặc hết thời gian khôi phục.',true);
      return;
    }
    throw error;
  }
  if (app.socket) await app.socket.disconnect();
  const receipt = app.session;
  app.socket = new RoomSocket(receipt, {
    onStatus: online => {
      if (app.session?.playerId !== receipt.playerId) return;
      app.socketOnline = online;
      app.offlineSince = online ? null : (app.offlineSince || Date.now());
      updateNavigation();
      if (app.page === 'room') render();
    },
    onState: snapshot => {
      if (app.session?.playerId === receipt.playerId) applySnapshot(snapshot);
    },
    onAck: payload => {
      if (app.session?.playerId === receipt.playerId) handleSocketEvent(payload);
    },
    onConnected: async () => {
      if (app.session?.playerId !== receipt.playerId) return;
      await syncClock();
      await fetchPersonalSnapshot().catch(async error => {
        if (['FORBIDDEN','NOT_FOUND','403','404'].includes(error.code)) {
          await clearRoom(); navigate('home');
        } else report(error);
      });
    },
    onError: error => console.warn('[WebSocket]',error),
  });
  app.socket.connect();
  navigate('room');
}

function handleSocketEvent(payload) {
  if (payload.type === 'ROOM_CLOSED' || payload.type === 'REMOVED') {
    toast(payload.message || 'Bạn đã rời phòng.',true);
    clearRoom().then(() => navigate('home'));
    return;
  }
  if (payload.type !== 'ANSWER_ACK') return;
  if (!app.pendingRequest || payload.requestId !== app.pendingRequest.id) return;
  if (payload.accepted) {
    if (payload.option !== undefined && payload.option !== null) app.selectedOption = payload.option;
    app.pendingRequest = null;
    toast(payload.code === 'ALREADY_SUBMITTED' ? 'Đã ghi nhận câu trả lời trước đó.' : 'Đã gửi câu trả lời.');
  } else {
    app.selectedOption = null; app.pendingRequest = null;
    toast(payload.message || 'Câu trả lời không hợp lệ.',true);
  }
  if (app.page === 'room') render();
}

function updateTimer() {
  if (!app.room || app.page !== 'room' || !app.room.deadlineAt) return;
  const ms = Math.max(0, app.room.deadlineAt - (Date.now()+app.clockOffset));
  const seconds = Math.ceil(ms/1000);
  const label = `${String(Math.floor(seconds/60)).padStart(2,'0')}:${String(seconds%60).padStart(2,'0')}`;
  const element = document.getElementById('countdown-live');
  if (element) { element.textContent = label; element.classList.toggle('warning',seconds <= 5); }
  const big = document.getElementById('countdown-big');
  if (big) big.textContent = String(seconds);
  if (app.room.phase === 'QUESTION_OPEN' && ms <= 0)
    document.querySelectorAll('[data-action="answer"]').forEach(button => {button.disabled = true;});
}

function sendAnswer(option) {
  const room = app.room;
  if (!room || room.phase !== 'QUESTION_OPEN' || app.selectedOption !== null || app.pendingRequest) return;
  const me = room.players.find(p => p.id === app.session?.playerId);
  if (me?.answered || !app.socketOnline) return;
  if (Date.now()+app.clockOffset > room.deadlineAt) return toast('Câu hỏi đã hết giờ.',true);
  const requestId = crypto.randomUUID();
  app.selectedOption = option;
  app.pendingRequest = {id:requestId, option, roundId:room.roundId};
  try { app.socket.sendAnswer(room.roundId,option,requestId); }
  catch (error) { app.selectedOption = null; app.pendingRequest = null; report(error); }
  render();
}

async function handleForm(form) {
  const data = Object.fromEntries(new FormData(form).entries());
  const action = form.dataset.form;
  const button = form.querySelector('[type="submit"]');
  if (button) button.disabled = true;
  try {
    if (action === 'login' || action === 'register') {
      if (app.session) throw new Error('Hãy rời phòng trước khi thay đổi tài khoản.');
      await api(`/auth/${action}`, {method:'POST',body:{username:data.username,password:data.password}});
      await loadAuth();
      await refreshHome();
      toast(action==='register'?'Đã tạo tài khoản.':'Đăng nhập thành công.');
      navigate('home');
    } else if (action === 'join-room' || action === 'create-room') {
      if (app.session) throw new Error('Bạn đang ở trong phòng khác.');
      const receipt = action === 'join-room'
        ? await api(`/rooms/${encodeURIComponent(data.roomCode.trim().toUpperCase())}/join`, {
            method:'POST',body:{nickname:data.nickname.trim()}})
        : await api('/rooms', {method:'POST',body:{nickname:data.nickname.trim(),quizSetId:Number(data.quizSetId)}});
      persistSession(receipt);
      await restoreRoom();
    } else if (action === 'admin-set') {
      const payload = {title:data.title,description:data.description,category:data.category,
        secondsPerQuestion:Number(data.secondsPerQuestion),published:!!data.published};
      const id = data.id ? Number(data.id) : null;
      const saved = await api(id?`/admin/quizzes/${id}`:'/admin/quizzes',{
        method:id?'PUT':'POST',body:payload});
      app.editingSetId = null; app.selectedSetId = saved.id;
      await loadAdmin(); await refreshHome();
      toast(id?'Đã cập nhật bộ câu hỏi.':'Đã tạo bộ câu hỏi.');
    } else if (action === 'admin-question') {
      const payload = {position:Number(data.position),prompt:data.prompt,
        options:[data.option0,data.option1,data.option2,data.option3],
        correctOption:Number(data.correctOption),difficulty:data.difficulty};
      const id = app.editingQuestionId;
      await api(id?`/admin/questions/${id}`:`/admin/quizzes/${app.selectedSetId}/questions`, {
        method:id?'PUT':'POST',body:payload});
      app.editingQuestionId = null;
      await loadAdmin(); await refreshHome();
      toast(id?'Đã sửa câu hỏi.':'Đã thêm câu hỏi.');
    }
  } finally {
    if (button?.isConnected) button.disabled = false;
  }
}

async function handleAction(action,element) {
  switch (action) {
    case 'logout': {
      if (app.session) return toast('Hãy rời phòng trước khi đăng xuất.',true);
      await api('/auth/logout',{method:'POST'});
      app.history = []; app.stats = null; app.daily = [];
      await loadAuth(); navigate('home'); toast('Đã đăng xuất.'); break;
    }
    case 'copy-code': {
      await navigator.clipboard.writeText(app.session.roomCode); toast('Đã sao chép mã phòng.'); break;
    }
    case 'toggle-ready': {
      const self = app.room.players.find(p=>p.id===app.session.playerId);
      await api(`/rooms/${app.session.roomCode}/ready`,{
        method:'POST',token:app.session.playerToken,body:{ready:!self.ready}}); break;
    }
    case 'start-game': {
      await api(`/rooms/${app.session.roomCode}/start`,{
        method:'POST',token:app.session.playerToken}); break;
    }
    case 'answer': sendAnswer(Number(element.dataset.option)); break;
    case 'kick-player': {
      if (!await confirmAction('Loại người chơi?','Người chơi sẽ không được tiếp tục sử dụng phiên hiện tại.')) break;
      await api(`/rooms/${app.session.roomCode}/kick`,{
        method:'POST',token:app.session.playerToken,body:{playerId:element.dataset.id}});
      break;
    }
    case 'leave-room': case 'close-room': {
      if (!app.session) break;
      const host = app.room?.hostId === app.session.playerId;
      if (!await confirmAction(host?'Đóng phòng?':'Rời phòng?',host?'Phòng sẽ đóng cho mọi người.':'Bạn sẽ mất quyền quay lại phiên này.')) break;
      await api(`/rooms/${app.session.roomCode}/${host?'close':'leave'}`,{
        method:'POST',token:app.session.playerToken});
      await clearRoom(); navigate('home'); break;
    }
    case 'admin-new-set': app.editingSetId = null; render(); break;
    case 'admin-cancel-set': app.editingSetId = null; render(); break;
    case 'admin-edit-set': app.editingSetId = Number(element.dataset.id); render(); break;
    case 'admin-select-set': {
      app.selectedSetId = Number(element.dataset.id); app.editingQuestionId = null;
      await loadAdminQuestions(); render(); break;
    }
    case 'admin-delete-set': {
      if (!await confirmAction('Xóa bộ câu hỏi?','Các câu hỏi trong bộ này cũng bị xóa.')) break;
      await api(`/admin/quizzes/${element.dataset.id}`,{method:'DELETE'});
      app.selectedSetId = null; app.editingSetId = null;
      await loadAdmin(); await refreshHome(); toast('Đã xóa bộ câu hỏi.'); break;
    }
    case 'admin-edit-question': app.editingQuestionId = Number(element.dataset.id); render(); break;
    case 'admin-cancel-question': app.editingQuestionId = null; render(); break;
    case 'admin-delete-question': {
      if (!await confirmAction('Xóa câu hỏi?','Không thể hoàn tác thao tác này.')) break;
      await api(`/admin/questions/${element.dataset.id}`,{method:'DELETE'});
      app.editingQuestionId = null; await loadAdmin(); await refreshHome(); toast('Đã xóa câu hỏi.'); break;
    }
    case 'refresh-history': await loadHistory(); toast('Đã làm mới lịch sử.'); break;
    case 'history-detail': {
      app.historyDetail = await api(`/me/history/${element.dataset.id}`);
      render(); window.scrollTo(0,0); break;
    }
    case 'history-back': app.historyDetail = null; render(); break;
    default: break;
  }
}

document.addEventListener('click',event => {
  const nav = event.target.closest('[data-nav]');
  if (nav && !nav.hidden && !nav.closest('[hidden]')) { navigate(nav.dataset.nav); return; }
  const action = event.target.closest('[data-action]');
  if (action && !action.disabled) handleAction(action.dataset.action,action).catch(report);
});
document.addEventListener('submit',event => {
  const form = event.target.closest('[data-form]');
  if (form) { event.preventDefault(); handleForm(form).catch(report); }
});
document.getElementById('menu-toggle').addEventListener('click',()=>document.getElementById('sidebar').classList.toggle('open'));
document.addEventListener('keydown', event => {
  if (event.key==='Escape') document.getElementById('sidebar').classList.remove('open');
});
setInterval(updateTimer,150);

// A guest may be revoked by the server after the last socket is offline for 15 seconds.
// Re-check via HTTP rather than leaving a stale room visible with endless STOMP retries.
let checkingExpiredRoom = false;
setInterval(async () => {
  if (!app.session || app.socketOnline || !app.offlineSince ||
      Date.now() - app.offlineSince < 15_000 || checkingExpiredRoom) return;
  checkingExpiredRoom = true;
  try {
    const active = await api('/rooms/current');
    if (app.session && !app.socketOnline && active?.playerId !== app.session.playerId) {
      await clearRoom();
      navigate('home');
      await loadAuth();
      toast('Phiên chơi đã hết hạn. Bạn có thể tham gia phòng mới.', true);
    }
  } catch (error) {
    // Network errors should not terminate a recoverable session.
    console.debug('Đang chờ mạng để xác minh phiên chơi.', error);
  } finally {
    checkingExpiredRoom = false;
  }
}, 4_000);

async function boot() {
  render();
  try {
    await loadAuth();
    await Promise.all([refreshHome(),syncClock()]);
    const receipt = await api('/rooms/current');
    if (receipt?.roomCode) {
      persistSession(receipt);
      await restoreRoom();
    }
  } catch (error) { report(error); }
}
boot();
