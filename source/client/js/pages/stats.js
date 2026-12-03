import { app } from '../core/state.js';
import { fmt, pageTitle, statCard, shortTime, esc, empty } from '../core/ui.js';

export function renderStatistics() {
  if (app.auth.role !== 'ADMIN') return empty('shield-lock','Không có quyền','Chỉ Admin xem được thống kê hệ thống.');
  const s = app.globalStats || {};
  return `${pageTitle('QUẢN TRỊ','Thống kê hệ thống','Tổng hợp các trận đấu đã hoàn thành.')}
  <div class="stat-grid">${statCard('trophy','purple',fmt(s.matches),'Số trận')}${statCard('people','green',fmt(s.participants),'Lượt người chơi')}${statCard('cursor','blue',fmt(s.answers),'Lượt trả lời')}${statCard('check-circle','orange',fmt(s.correctAnswers),'Trả lời đúng')}</div>
  <div class="card card-padded mt-3"><h3>Trận gần đây</h3>
    ${app.globalHistory?.length ? app.globalHistory.map(m=>`<div class="history-item"><strong>${esc(m.quizTitle)}</strong><small>${shortTime(m.finishedAt)} · ${fmt(m.playerCount)} người</small></div>`).join('') : '<p class="muted">Chưa có dữ liệu.</p>'}</div>`;
}
