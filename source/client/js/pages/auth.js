import { app } from '../core/state.js';
import { esc, icon, pageTitle } from '../core/ui.js';

export function renderAuth(page) {
  if (app.auth.authenticated) return `<div class="card card-padded center-panel"><h2>Đã đăng nhập</h2><p>Bạn đang sử dụng tài khoản ${esc(app.auth.username)}.</p><button class="btn btn-primary" data-nav="home">Về trang chủ</button></div>`;
  const register = page === 'register';
  return `${pageTitle('TÀI KHOẢN', register?'Đăng ký':'Đăng nhập', register?'Tạo tài khoản để mở phòng và lưu lịch sử chơi.':'Đăng nhập để tạo phòng và xem kết quả các trận đã chơi.')}
    <div class="card card-padded auth-card"><form data-form="${register?'register':'login'}">
      <div class="field"><label for="auth-username">Tên đăng nhập</label><input id="auth-username" class="input" name="username" minlength="3" maxlength="30" pattern="[A-Za-z0-9_]{3,30}" autocomplete="username" required placeholder="username"></div>
      <div class="field mt-3"><label for="auth-password">Mật khẩu</label><input id="auth-password" class="input" name="password" type="password" minlength="8" maxlength="72" autocomplete="${register?'new-password':'current-password'}" required placeholder="Tối thiểu 8 ký tự"></div>
      ${register ? `<p class="small muted mt-3">Tên đăng nhập gồm chữ, số và dấu gạch dưới. Không yêu cầu email.</p>` : ''}
      <button class="btn btn-primary btn-full mt-3" type="submit">${icon(register?'person-plus':'box-arrow-in-right')} ${register?'Tạo tài khoản':'Đăng nhập'}</button>
    </form><div class="auth-switch">${register?'Đã có tài khoản?':'Chưa có tài khoản?'} <button class="link-action" data-nav="${register?'login':'register'}">${register?'Đăng nhập':'Đăng ký'}</button></div></div>`;
}
