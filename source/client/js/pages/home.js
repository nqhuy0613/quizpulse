import { app } from '../core/state.js';
import { esc, fmt, icon, pageTitle, empty, tag } from '../core/ui.js';

export function renderHome() {
  const authenticated = app.auth.authenticated;
  const continuing = app.session ? `<div class="card card-padded row between wrap mb-3">
    <div><strong>Phòng ${esc(app.session.roomCode)}</strong><div class="small muted">${esc(app.session.nickname)} · Có thể tiếp tục chơi</div></div>
    <button class="btn btn-primary" data-nav="room">Tiếp tục phòng ${icon('arrow-right')}</button></div>` : '';
  const cards = app.quizzes.map(q => `<article class="card quiz-card">
    <div class="quiz-visual">${icon('collection-fill')}<span style="margin-left:auto">${tag(q.category)}</span></div>
    <div class="quiz-body"><h3>${esc(q.title)}</h3><p>${esc(q.description)}</p>
    <div class="quiz-meta">${icon('list-check')} ${fmt(q.questionCount)} câu &nbsp; ${icon('clock')} ${fmt(q.secondsPerQuestion)} giây/câu</div></div>
  </article>`).join('');
  return `${pageTitle('TRẮC NGHIỆM', 'Chơi trắc nghiệm cùng bạn bè', 'Tham gia một phòng bằng mã hoặc đăng nhập để tạo phòng mới.')}
    ${continuing}
    <div class="join-hero" id="play-forms">
      <div class="card join-card"><div class="big-icon">${icon('box-arrow-in-right')}</div>
        <h3>Tham gia phòng</h3><p>Không cần tài khoản. Nhập mã và biệt danh để bắt đầu.</p>
        <form data-form="join-room"><div class="field"><label>Biệt danh</label><input class="input" name="nickname" minlength="2" maxlength="20" placeholder="Tên hiển thị" required></div>
        <div class="field"><label>Mã phòng</label><input class="input" name="roomCode" minlength="6" maxlength="6" placeholder="Ví dụ: M4X9AB" required style="text-transform:uppercase"></div>
        <button class="btn btn-primary btn-full" type="submit">Vào phòng ${icon('arrow-right')}</button></form>
      </div>
      <div class="card join-card alt"><div class="big-icon">${icon('plus-square-fill')}</div>
        <h3>Tạo phòng</h3>
        ${authenticated ? `<p>Chọn bộ câu hỏi, tạo phòng và chia sẻ mã với bạn bè.</p>
          <form data-form="create-room"><div class="field"><label>Biệt danh</label><input class="input" name="nickname" minlength="2" maxlength="20" value="${esc(app.auth.username)}" required></div>
          <div class="field"><label>Bộ câu hỏi</label><select name="quizSetId" class="input" required>${app.quizzes.map(q=>`<option value="${q.id}">${esc(q.title)} (${q.questionCount} câu)</option>`).join('')}</select></div>
          <button type="submit" class="btn btn-ghost btn-full" ${app.quizzes.length?'':'disabled'}>Tạo phòng ${icon('arrow-right')}</button></form>`
          : `<p>Đăng nhập hoặc tạo tài khoản để mở phòng và làm chủ phòng.</p>
          <button class="btn btn-ghost btn-full" data-nav="login">Đăng nhập để tạo phòng</button>`}
      </div>
    </div>
    <section class="mt-4"><div class="section-title"><div><h2>Bộ câu hỏi</h2><p class="small mb-0">Các bộ câu hỏi đang mở để chơi.</p></div></div>
      <div class="quiz-grid">${cards || empty('collection','Chưa có bộ câu hỏi','Hãy quay lại sau.')}</div></section>`;
}
