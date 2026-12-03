import { app } from '../core/state.js';
import { esc, fmt, icon, tag, pageTitle, empty } from '../core/ui.js';
const PHASES = { LOBBY:['Phòng chờ','tag-blue'], COUNTDOWN:['Sắp bắt đầu','tag-yellow'], QUESTION_OPEN:['Đang trả lời','tag-green'], ANSWER_REVEAL:['Đáp án','tag-purple'], LEADERBOARD:['Xếp hạng','tag-purple'], FINISHED:['Hoàn thành','tag-green'] };

function renderRoom() {
  if (!app.session) return empty('controller','Chưa có phòng chơi','Hãy tạo phòng hoặc tham gia từ trang chủ.', '<button class="btn btn-primary" data-nav="home">Về trang chủ</button>');
  const r = app.room;
  if (!r) return '<div class="loading-page"><span class="spinner"></span> Đang khôi phục phiên chơi...</div>';
  const self = r.players.find(player => player.id === app.session.playerId);
  const host = r.hostId === app.session.playerId;
  const status = PHASES[r.phase] || [r.phase,''];
  const closeButton = host ? `<button class="btn btn-sm btn-ghost" data-action="close-room">${icon('x-circle')} Đóng phòng</button>`
    : `<button class="btn btn-sm btn-ghost" data-action="leave-room">${icon('box-arrow-left')} Rời phòng</button>`;
  const content = {
    LOBBY: () => renderLobby(r, self),
    COUNTDOWN: () => `<div class="countdown-container"><div class="waiting-orb">${icon('rocket-takeoff-fill')}</div><div class="eyebrow">SẴN SÀNG XUẤT PHÁT?</div><div id="countdown-big" class="countdown-number">3</div><p>Trò chơi sắp bắt đầu. Hãy chuẩn bị nhé!</p></div>`,
    QUESTION_OPEN: () => renderQuestion(r),
    ANSWER_REVEAL: () => renderReveal(r),
    LEADERBOARD: () => renderLeaderboard(r),
    FINISHED: () => renderFinished(r),
  }[r.phase]?.() || empty('hourglass','Đang chờ','Vui lòng chờ Server cập nhật trạng thái.');
  return `<div class="room-header">
    ${pageTitle('PHÒNG ' + r.code, r.quizTitle, `Phòng ${r.code} · ${r.players.length}/${r.maxPlayers} người · ${r.questionCount} câu hỏi`, `<div class="row wrap">${tag(status[0],status[1])}${closeButton}</div>`)}
  </div>
  <div class="room-layout"><div class="card game-panel">
    <div class="game-status"><div class="row wrap">${tag(r.phase === 'LOBBY' ? 'CHỜ NGƯỜI CHƠI' : `CÂU ${r.currentQuestionNumber} / ${r.questionCount}`,'tag-purple')}
      ${r.phase === 'QUESTION_OPEN' ? tag(`${r.answeredCount || 0}/${r.players.length} đã trả lời`,'tag-blue') : ''}</div>
      ${['COUNTDOWN','QUESTION_OPEN','ANSWER_REVEAL','LEADERBOARD'].includes(r.phase) ? `<div class="row">${icon('clock-history')} <span class="timer-display" id="countdown-live">--:--</span></div>` : ''}
    </div>
    ${r.phase !== 'LOBBY' && r.phase !== 'COUNTDOWN' ? `<div class="progress-track"><div class="progress-fill" style="width:${Math.max(0, Math.min(100,(r.currentQuestionNumber/r.questionCount)*100))}%"></div></div>` : ''}
    ${!app.socketOnline ? `<div class="error-state mb-3">${icon('wifi-off')} Đã mất kết nối WebSocket. Trò chơi vẫn chạy trên Server; đang tự động thử kết nối lại...</div>` : ''}
    ${content}
  </div>
  <div class="room-aside">
    <div class="card card-padded"><div class="panel-heading"><div><h3>${icon('people-fill')} Người chơi</h3><div class="panel-subheading">${r.players.length} / ${r.maxPlayers} · cập nhật trực tiếp</div></div>${tag('Trực tuyến','tag-green')}</div>
      ${r.players.map(p => renderPlayer(p,r,host)).join('')}
    </div>
    <div class="card card-padded"><h3>Thông tin phòng</h3>
      <div class="row between small mb-2"><span class="muted">Mã phòng</span><strong style="letter-spacing:2px">${esc(r.code)}</strong></div>
      <div class="row between small"><span class="muted">Kết nối</span>${tag(app.socketOnline ? 'Ổn định' : 'Đang khôi phục', app.socketOnline ? 'tag-green' : 'tag-red')}</div>
    </div>
  </div></div>`;
}

function renderPlayer(p, r, isHost) {
  const me = p.id === app.session?.playerId;
  const subtitle = r.phase === 'LOBBY' ? `${p.host ? 'Chủ phòng' : p.ready ? 'Đã sẵn sàng' : 'Chưa sẵn sàng'}`
    : `${fmt(p.score)} điểm · ${fmt(p.correctCount)} câu đúng`;
  const kick = isHost && !p.host && r.phase === 'LOBBY' ? `<button class="icon-button btn-icon player-actions" title="Mời ra khỏi phòng" data-action="kick-player" data-id="${esc(p.id)}">${icon('x-lg')}</button>` : '';
  return `<div class="player-row"><div class="player-avatar">${esc(p.nickname.charAt(0).toUpperCase())}</div>
    <div class="grow"><div class="player-name">${esc(p.nickname)} ${me ? tag('BẠN','tag-purple') : ''} ${p.host ? icon('star-fill','yellow-text') : ''}</div>
    <div class="player-subtitle"><span class="status-dot ${p.online?'':'offline'}"></span> ${esc(subtitle)} ${r.phase === 'QUESTION_OPEN' && p.answered ? ' · ✓ Đã gửi' : ''}</div></div>
    ${kick}
  </div>`;
}

function renderLobby(r, self) {
  const isHost = r.hostId === app.session.playerId;
  const allReady = r.players.length >= 2 && r.players.every(p => p.ready);
  return `<div class="center mb-3"><div class="eyebrow">MỜI BẠN BÈ CÙNG THAM GIA</div><h2 class="mb-3">Phòng chờ của bạn</h2><p>Chia sẻ mã sau. Trận đấu bắt đầu khi mọi người đã sẵn sàng.</p></div>
    <div class="lobby-box"><div class="tiny muted">MÃ THAM GIA</div><div class="lobby-code-big">${esc(r.code)}</div>
      <button class="btn btn-sm btn-ghost" data-action="copy-code">${icon('clipboard')} Sao chép mã phòng</button>
      <div class="lobby-meta"><span>${icon('people')} ${r.players.length}/${r.maxPlayers} người</span><span>${icon('list-ol')} ${r.questionCount} câu</span><span>${icon('clock')} ${r.secondsPerQuestion}s/câu</span></div>
    </div>
    ${isHost ? `<div class="center"><button class="btn btn-primary btn-lg" data-action="start-game" ${allReady && app.socketOnline ? '' : 'disabled'}>${icon('play-circle-fill')} Bắt đầu trò chơi</button>
    <p class="small mt-2">${r.players.length < 2 ? 'Cần ít nhất hai người chơi.' : allReady ? 'Mọi người đã sẵn sàng!' : 'Đang chờ tất cả người chơi bấm Sẵn sàng.'}</p></div>`
      : `<div class="center"><button class="btn ${self?.ready?'btn-ghost':'btn-cyan'} btn-lg" data-action="toggle-ready" ${app.socketOnline?'':'disabled'}>
        ${icon(self?.ready ? 'check2-circle' : 'hand-thumbs-up-fill')} ${self?.ready ? 'Đã sẵn sàng — bấm để hủy' : 'Tôi đã sẵn sàng'}</button>
        <p class="small mt-2">Chủ phòng sẽ bắt đầu khi mọi người đã sẵn sàng.</p></div>`}`;
}

function renderQuestion(r) {
  const q = r.question;
  if (!q) return empty('hourglass','Đợi câu hỏi','Server chưa gửi câu hỏi hiện tại.');
  const self = r.players.find(p => p.id === app.session.playerId);
  const answered = self?.answered || app.selectedOption !== null || !!app.pendingRequest;
  return `<div class="row between mb-3"><span class="question-number">TRẮC NGHIỆM · ${esc(q.difficulty)}</span>${tag('CHỌN 1 ĐÁP ÁN','tag-blue')}</div>
    <div class="question-title">${esc(q.prompt)}</div>
    <div class="answer-grid">${q.options.map((opt,i) => `<button class="answer-option ${app.selectedOption===i ? 'selected':''}" data-action="answer" data-option="${i}"
      ${answered || !app.socketOnline ? 'disabled' : ''}><span class="letter">${'ABCD'[i]}</span><strong>${esc(opt)}</strong>
      ${app.selectedOption===i ? icon('check-circle-fill','green-text') : ''}</button>`).join('')}</div>
    <div class="answer-hint">${answered ? `${icon('check-circle','green-text')} ${app.pendingRequest ? 'Đang chờ Server xác nhận...' : 'Đáp án đã được gửi. Chờ công bố kết quả.'}`
      : `${icon('info-circle')} Chỉ được chọn một lần. Server sẽ từ chối câu trả lời quá hạn hoặc gửi lặp.`}</div>`;
}

function renderReveal(r) {
  const q = r.question;
  if (!q) return '<div class="loading-page">Đang công bố đáp án...</div>';
  const selected = app.selectedOption;
  const answered = selected !== null;
  const correct = answered && selected === q.correctOption;
  return `<div class="row between mb-3"><span class="question-number">KẾT QUẢ CÂU ${r.currentQuestionNumber}</span>${tag('ĐÃ ĐÓNG','tag-yellow')}</div>
    <div class="question-title">${esc(q.prompt)}</div>
    <div class="answer-grid">${q.options.map((opt,i) => `<div class="answer-option ${i===q.correctOption?'correct':answered && i===selected?'wrong':''}"><span class="letter">${'ABCD'[i]}</span><strong>${esc(opt)}</strong>${i===q.correctOption ? icon('check-circle-fill','green-text') : ''}</div>`).join('')}</div>
    <div class="result-banner ${correct?'correct':''}"><strong>${correct ? `${icon('stars')} Chính xác!` : answered ? 'Lần sau sẽ tốt hơn!' : 'Bạn chưa trả lời câu này'}</strong>
    <div class="small muted mt-2">Đáp án đúng: ${'ABCD'[q.correctOption]} · ${esc(q.options[q.correctOption])}. Bảng xếp hạng sẽ xuất hiện ngay sau đây.</div></div>`;
}

function scoreRows(r, max = 12) {
  return `<div class="results-rows">${r.players.slice(0,max).map((p,i) => `<div class="result-player"><span class="result-rank ${['gold','silver','bronze'][i]||''}">${i+1}</span><div><strong>${esc(p.nickname)} ${p.id===app.session.playerId?'(Bạn)':''}</strong><div class="small muted">${fmt(p.correctCount)} đúng · ${fmt(p.answeredCount)} đã trả lời</div></div><strong class="score">${fmt(p.score)} <span class="tiny muted">PTS</span></strong></div>`).join('')}</div>`;
}

function renderLeaderboard(r) {
  return `<div class="center mb-3"><div class="eyebrow">CẬP NHẬT THỜI GIAN THỰC</div><h2>${icon('bar-chart-fill')} Bảng xếp hạng</h2><p>Điểm được tính từ câu trả lời đã xác minh ở Server.</p></div>${scoreRows(r)}<p class="small center mt-3">Câu tiếp theo sẽ bắt đầu tự động...</p>`;
}

function renderFinished(r) {
  const champion = r.players[0];
  return `<div class="center"><div class="trophy">${icon('trophy-fill')}</div><div class="eyebrow">TRẬN ĐẤU KẾT THÚC</div>
    <h2>Chúc mừng ${esc(champion?.nickname || 'mọi người')}!</h2><p>Đã hoàn thành ${fmt(r.questionCount)} câu hỏi.</p></div>
    <div class="mt-3">${scoreRows(r)}</div><div class="row wrap mt-3">${app.auth.authenticated ? `<button class="btn btn-primary" data-nav="history">${icon('clock-history')} Xem lịch sử</button>` : ''}
    <button class="btn btn-ghost" data-action="close-room">${icon('house-door')} Trở về trang chủ</button></div>`;
}
export { renderRoom };
