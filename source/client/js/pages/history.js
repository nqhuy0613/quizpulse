import { app } from '../core/state.js';
import { esc, fmt, icon, pageTitle, empty, tag, shortTime, statCard } from '../core/ui.js';

export function renderHistory() {
  if (!app.auth.authenticated) return empty('lock', 'Cần đăng nhập', 'Lịch sử được lưu cho tài khoản đã đăng nhập.', '<button class="btn btn-primary" data-nav="login">Đăng nhập</button>');
  const detail = app.historyDetail;
  if (detail) {
    const m = detail.match;
    return `${pageTitle('LỊCH SỬ TRẬN', m.quizTitle, `Phòng ${m.roomCode} · ${shortTime(m.finishedAt)}`, '<button class="btn btn-ghost" data-action="history-back">Quay lại</button>')}
    <div class="card card-padded"><h3>Thứ hạng</h3><div class="results-rows">${detail.players.map((p,i) => `<div class="result-player"><span class="result-rank">${i+1}</span><div><strong>${esc(p.nickname)}</strong><div class="small muted">${fmt(p.correctCount)} câu đúng</div></div><strong class="score">${fmt(p.score)} điểm</strong></div>`).join('')}</div></div>
    <div class="card card-padded mt-3"><h3>Câu trả lời</h3>${detail.answers.map(a=>`<div class="activity-item"><strong>Câu ${a.questionNumber} · ${'ABCD'[a.selectedOption]}</strong>${tag(`${a.correct?'+':''}${a.points} điểm`,a.correct?'tag-green':'tag-red')}</div>`).join('')}</div>`;
  }
  const s = app.stats || {};
  return `${pageTitle('TÀI KHOẢN', 'Lịch sử của tôi', 'Những trận tham gia bằng tài khoản đăng nhập được lưu tại đây.')}
    <div class="stat-grid">
      ${statCard('trophy-fill','purple',fmt(s.matches),'Trận hoàn thành')}
      ${statCard('lightning-fill','green',fmt(s.totalScore),'Tổng điểm')}
      ${statCard('check2-all','blue',fmt(s.correctAnswers),'Đáp án đúng')}
      ${statCard('star-fill','orange',fmt(s.bestScore),'Điểm cao nhất')}
    </div>
    <div class="card card-padded mt-3"><div class="panel-heading"><h3>Hoạt động gần đây</h3></div><div class="chart-wrap"><canvas id="activity-chart"></canvas></div></div>
    <section class="card card-padded mt-3"><div class="panel-heading"><h3>Các trận đã chơi</h3><button class="btn btn-sm btn-ghost" data-action="refresh-history">${icon('arrow-clockwise')} Làm mới</button></div>
      ${app.history.length ? app.history.map(m=>`<div class="history-item"><div class="history-icon">${icon('trophy')}</div><div><strong>${esc(m.quizTitle)}</strong><small>${shortTime(m.finishedAt)} · ${fmt(m.score)} điểm · ${fmt(m.correctCount)} câu đúng</small></div><button class="btn btn-sm btn-ghost" data-action="history-detail" data-id="${m.id}">Chi tiết</button></div>`).join('')
        : empty('calendar2-x','Chưa có trận đấu','Trận hoàn thành khi đã đăng nhập sẽ được lưu tại đây.')}</section>`;
}

export function paintChart() {
  const canvas = document.getElementById('activity-chart');
  if (!canvas || !window.Chart) return;
  app.chart = new window.Chart(canvas, {type:'bar',
    data: {labels:app.daily.map(d=>d.day),datasets:[{data:app.daily.map(d=>Number(d.matches)),backgroundColor:'#8b83ef',borderRadius:6,label:'Trận'}]},
    options:{responsive:true,maintainAspectRatio:false,plugins:{legend:{display:false}},scales:{y:{beginAtZero:true,ticks:{precision:0}}}}});
}
