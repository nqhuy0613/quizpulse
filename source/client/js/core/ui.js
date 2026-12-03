export const esc = value => String(value ?? '').replace(/[&<>"']/g, character => ({
  '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
})[character]);
export const fmt = n => Number(n ?? 0).toLocaleString('vi-VN');
export const icon = (name, extra = '') => `<i class="bi bi-${name} ${extra}" aria-hidden="true"></i>`;
export const tag = (text, tone = '') => `<span class="tag ${tone}">${esc(text)}</span>`;
export const shortTime = value => {
  if (!value) return '—';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? '—' : date.toLocaleString('vi-VN', {dateStyle:'short',timeStyle:'short'});
};
export function pageTitle(eyebrow, title, subtitle, actions = '') {
  return `<div class="page-title-row"><div><div class="eyebrow">${esc(eyebrow)}</div><h1>${esc(title)}</h1>${subtitle ? `<p class="muted mb-0">${esc(subtitle)}</p>` : ''}</div>${actions}</div>`;
}
export function empty(i, title, subtitle, action = '') {
  return `<div class="empty-state">${icon(i)}<h3>${esc(title)}</h3><p>${esc(subtitle)}</p>${action}</div>`;
}
export function statCard(i, color, value, label) {
  return `<div class="card stat-card"><div class="stat-icon ${color}">${icon(i)}</div><div class="stat-value">${value}</div><div class="stat-label">${esc(label)}</div></div>`;
}
