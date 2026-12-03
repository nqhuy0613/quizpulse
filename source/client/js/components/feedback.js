import { icon } from '../core/ui.js';
export function toast(message, error = false) {
  const container = document.querySelector('#toast-container');
  const element = document.createElement('div');
  element.className = `toast${error?' error':''}`;
  const indicator = document.createElement('i'); indicator.className = `bi bi-${error?'exclamation-circle-fill':'check-circle-fill'}`;
  const text = document.createElement('span'); text.textContent = message;
  const close = document.createElement('button'); close.innerHTML = icon('x-lg');
  close.setAttribute('aria-label','Đóng'); close.onclick = () => element.remove();
  element.append(indicator,text,close); container.append(element);
  setTimeout(() => element.remove(),4700);
}
export async function confirmAction(title,message) {
  const dialog = document.querySelector('#confirm-dialog');
  dialog.querySelector('#dialog-title').textContent = title;
  dialog.querySelector('#dialog-text').textContent = message;
  dialog.showModal();
  return await new Promise(resolve => dialog.addEventListener('close', () => resolve(dialog.returnValue === 'confirm'),{once:true}));
}
