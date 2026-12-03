import { app } from '../core/state.js';
import { esc, fmt, icon, tag, pageTitle, empty } from '../core/ui.js';
function adminFormSet() {
  const editing = app.adminSets.find(s => s.id === app.editingSetId);
  return `<form data-form="admin-set" class="mb-3">
    <input type="hidden" name="id" value="${editing?.id ?? ''}" />
    <div class="form-grid">
      <div class="field"><label>Tên bộ câu hỏi</label><input class="input" name="title" maxlength="140" required placeholder="VD: Lập trình mạng" value="${esc(editing?.title||'')}"></div>
      <div class="field"><label>Chủ đề</label><input class="input" name="category" maxlength="60" required placeholder="VD: CÔNG NGHỆ" value="${esc(editing?.category||'')}"></div>
      <div class="field"><label>Thời gian một câu (giây)</label><input class="input" name="secondsPerQuestion" type="number" min="5" max="90" required value="${editing?.secondsPerQuestion||15}"></div>
      <div class="field" style="justify-content:end"><label class="check-row"><input type="checkbox" name="published" ${editing?.published===false?'':'checked'}> Hiển thị cho người chơi</label></div>
    </div>
    <div class="field mt-2"><label>Mô tả</label><textarea class="input" name="description" maxlength="600" placeholder="Mô tả ngắn về bộ câu hỏi">${esc(editing?.description||'')}</textarea></div>
    <div class="row wrap mt-3"><button type="submit" class="btn btn-primary">${icon(editing?'floppy-fill':'plus-lg')} ${editing?'Lưu thay đổi':'Tạo bộ câu hỏi'}</button>
    ${editing?'<button type="button" class="btn btn-ghost" data-action="admin-cancel-set">Hủy chỉnh sửa</button>':''}</div>
  </form>`;
}

function adminFormQuestion() {
  const edit = app.adminQuestions.find(q => q.id === app.editingQuestionId);
  const opts = edit?.options || ['','','',''];
  return `<form data-form="admin-question"><div class="row between mb-2"><h3>${edit?'Sửa câu hỏi':'Thêm câu hỏi mới'}</h3>${edit ? `<button class="btn btn-sm btn-ghost" type="button" data-action="admin-cancel-question">Hủy sửa</button>`:''}</div>
    <div class="field"><label>Nội dung câu hỏi</label><textarea class="input" name="prompt" maxlength="800" required placeholder="Nhập nội dung câu hỏi...">${esc(edit?.prompt||'')}</textarea></div>
    <div class="form-grid mt-2">${opts.map((opt,i)=>`<div class="field"><label>Đáp án ${'ABCD'[i]}</label><input class="input" name="option${i}" maxlength="350" required value="${esc(opt)}" placeholder="Lựa chọn ${'ABCD'[i]}"></div>`).join('')}</div>
    <div class="form-grid mt-2"><div class="field"><label>Đáp án đúng</label><select class="input" name="correctOption">${[0,1,2,3].map(i=>`<option value="${i}" ${i===(edit?.correctOption??0)?'selected':''}>${'ABCD'[i]}</option>`).join('')}</select></div>
    <div class="field"><label>Độ khó</label><select class="input" name="difficulty">${['EASY','MEDIUM','HARD'].map(v=>`<option value="${v}" ${v===(edit?.difficulty||'MEDIUM')?'selected':''}>${v}</option>`).join('')}</select></div></div>
    <div class="field mt-2"><label>Thứ tự câu hỏi</label><input class="input" name="position" type="number" min="1" max="10000" required value="${edit?.position||app.adminQuestions.length+1}"></div>
    <button class="btn btn-primary mt-3" type="submit">${icon(edit?'floppy-fill':'plus-circle-fill')} ${edit?'Lưu câu hỏi':'Thêm vào bộ câu hỏi'}</button>
  </form>`;
}

function renderAdmin() {
  if (app.auth.role !== 'ADMIN') {
    return empty('shield-lock', 'Không có quyền quản trị', 'Vui lòng đăng nhập với tài khoản quản trị.');
  }
  const selected = app.adminSets.find(set=>set.id===app.selectedSetId);
  return `${pageTitle('QUẢN TRỊ', 'Ngân hàng câu hỏi', 'Quản lý bộ đề và nội dung câu hỏi.')}
    <div class="admin-layout"><div class="card card-padded"><div class="panel-heading"><h3>Danh sách bộ câu hỏi</h3>${tag(app.adminSets.length+' BỘ','tag-purple')}</div>
    <div class="admin-list">${app.adminSets.map(s=> `<button class="admin-set-row ${s.id===app.selectedSetId?'selected':''}" data-action="admin-select-set" data-id="${s.id}">
      ${icon('collection-fill')}<span><strong>${esc(s.title)}</strong><small>${s.questionCount} câu · ${s.published?'Công khai':'Nháp'}</small></span></button>`).join('') || '<p class="small muted">Chưa có bộ câu hỏi.</p>'}</div>
    <hr class="separator"/><div class="row wrap"><button class="btn btn-sm btn-primary" data-action="admin-new-set">${icon('plus-circle')} Tạo mới</button></div></div>
    <div style="display:grid;gap:18px;min-width:0">
      <div class="card card-padded"><div class="panel-heading"><div><h3>${app.editingSetId?'Chỉnh sửa bộ câu hỏi':'Tạo bộ câu hỏi'}</h3><div class="panel-subheading">Thêm thông tin và thiết lập thời gian câu hỏi.</div></div></div>${adminFormSet()}</div>
      ${selected ? `<div class="card card-padded"><div class="panel-heading"><div><h3>Câu hỏi · ${esc(selected.title)}</h3><div class="panel-subheading">${app.adminQuestions.length} câu · Quản lý nội dung và đáp án.</div></div>
      <div class="row wrap"><button class="btn btn-sm btn-ghost" data-action="admin-edit-set" data-id="${selected.id}">${icon('pencil')} Sửa bộ</button><button class="btn btn-sm btn-danger" data-action="admin-delete-set" data-id="${selected.id}">${icon('trash')} Xóa bộ</button></div></div>
      ${adminFormQuestion()}<hr class="separator"/><div class="question-list">${app.adminQuestions.map(q=> `<div class="question-list-item"><div class="row between wrap">${tag('#'+q.position,'tag-blue')}${tag(q.difficulty,'tag-purple')}</div>
        <strong>${esc(q.prompt)}</strong><p>${q.options.map((o,i)=>`<span class="${i===q.correctOption?'green-text':''}">${'ABCD'[i]}. ${esc(o)}</span>`).join(' · ')}</p>
        <div class="action-row"><button class="btn btn-sm btn-ghost" data-action="admin-edit-question" data-id="${q.id}">${icon('pencil')} Sửa</button>
        <button class="btn btn-sm btn-danger" data-action="admin-delete-question" data-id="${q.id}">${icon('trash')} Xóa</button></div></div>`).join('') || empty('inbox','Chưa có câu hỏi','Hãy tạo câu hỏi đầu tiên bên trên.')}</div></div>`
      : `<div class="card card-padded">${empty('arrow-left-circle','Chọn một bộ câu hỏi','Chọn bộ bên trái để quản lý câu hỏi, hoặc tạo bộ mới.')}</div>`}
    </div></div>`;
}
export { renderAdmin };
