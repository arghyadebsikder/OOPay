/* Shared display preferences and accessible progressive enhancements. */
(() => {
  'use strict';
  const $ = (q, root = document) => root.querySelector(q);
  const $$ = (q, root = document) => [...root.querySelectorAll(q)];
  const read = (key, fallback) => { try { return JSON.parse(localStorage.getItem(key)) ?? fallback; } catch { return fallback; } };
  const write = (key, value) => { try { localStorage.setItem(key, JSON.stringify(value)); } catch {} };
  const root = document.documentElement;
  function theme(choice) {
    if (choice) { root.dataset.themePreference = choice; try { localStorage.setItem('oopay-theme', choice); } catch {} }
    const preference = root.dataset.themePreference || 'system';
    root.dataset.theme = preference === 'dark' || preference === 'system' && matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
    $$('[data-theme-choice]').forEach(b => { b.setAttribute('aria-pressed', String(b.dataset.themeChoice === preference)); });
    $$('canvas').forEach(canvas => {
      const chart = window.Chart?.getChart(canvas);
      if (chart) { chart.options.color = getComputedStyle(root).getPropertyValue('--slate-blue'); if (chart.config.type === 'doughnut') chart.data.datasets[0].borderColor = getComputedStyle(root).getPropertyValue('--surface'); chart.update('none'); }
    });
  }
  // A small appearance control is also available on registration and public pages.
  if (!$('[data-theme-choice]')) {
    const button = document.createElement('button'); button.className = 'public-theme'; button.type = 'button'; button.textContent = '◐'; button.setAttribute('aria-label', 'Switch light or dark appearance'); button.addEventListener('click', () => theme(root.dataset.theme === 'dark' ? 'light' : 'dark')); document.body.append(button);
  }
  $$('[data-theme-choice]').forEach(b => b.addEventListener('click', () => theme(b.dataset.themeChoice)));
  matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => theme());
  window.addEventListener('storage', e => { if (e.key === 'oopay-theme') { root.dataset.themePreference = e.newValue || 'system'; theme(); } });
  theme();

  const profile = $('#profile-toggle'), panel = $('#profile-panel');
  function closeProfile() { if (panel) panel.hidden = true; profile?.setAttribute('aria-expanded', 'false'); }
  profile?.addEventListener('click', () => { panel.hidden = !panel.hidden; profile.setAttribute('aria-expanded', String(!panel.hidden)); });
  document.addEventListener('click', e => { if (!e.target.closest('.profile-menu')) closeProfile(); });
  document.addEventListener('keydown', e => { if (e.key === 'Escape') { const open = panel && !panel.hidden; closeProfile(); if (open) profile.focus(); } });

  function loginMode(admin) {
    const credential = $('#password'); if (!$('#login-form')) return;
    credential.value = ''; credential.maxLength = admin ? 72 : 5; credential.minLength = admin ? 8 : 5;
    credential.inputMode = admin ? 'text' : 'numeric'; credential.placeholder = admin ? 'Enter your password' : 'Enter your PIN';
    if (admin) credential.removeAttribute('pattern'); else credential.pattern = '[0-9]{5}';
    $('#credential-label').textContent = admin ? 'Administrator password' : '5-digit PIN';
    $('#credential-hint').textContent = admin ? 'Passwords are used for administrators only.' : 'Use the same PIN for sign-in and payments.';
    $$('[data-login-kind]').forEach(b => { const active = (b.dataset.loginKind === 'admin') === admin; b.classList.toggle('active', active); b.setAttribute('aria-pressed', String(active)); });
    $$('.google-button').forEach(b => b.hidden = admin);
  }
  $$('[data-login-kind]').forEach(b => b.addEventListener('click', () => loginMode(b.dataset.loginKind === 'admin')));
  $$('[data-demo-user]').forEach(b => b.addEventListener('click', () => { const admin = b.hasAttribute('data-demo-admin'); loginMode(admin); $('#mobile').value = b.dataset.demoUser; $('#password').value = admin ? 'DemoPass123!' : '12345'; }));
  if ($('#login-form')) { let wasAdmin = false; $('#mobile').addEventListener('input', () => { const admin = $('#mobile').value === '01700000005'; if (admin !== wasAdmin) { loginMode(admin); wasAdmin = admin; } }); }

  // The POST starts immediately; only presentation waits for the minimum animation time.
  let processing = false;
  $$('form[data-payment-confirm]').forEach(form => form.addEventListener('submit', async e => {
    if (e.defaultPrevented || !form.checkValidity()) return;
    e.preventDefault(); if (processing) return; processing = true;
    const overlay = $('#payment-overlay'); overlay.hidden = false; document.body.classList.add('payment-processing'); document.body.setAttribute('aria-busy', 'true');
    const background = $$('.workspace,.sidebar,.bottom-nav'); background.forEach(el => el.inert = true);
    const button = $('button[type="submit"],button:not([type])', form); if (button) button.disabled = true;
    try {
      const [response] = await Promise.all([fetch(form.action, {method: 'POST', body: new FormData(form), credentials: 'same-origin'}), new Promise(resolve => setTimeout(resolve, 1200))]);
      if (!response.ok) throw new Error('The response could not be confirmed. Check your history before trying again.');
      if (!response.redirected) throw new Error('The payment response was unexpected. Check your history before trying again.');
      const url = new URL(response.url); if (url.origin !== location.origin) throw new Error('Unexpected payment destination.');
      location.assign(url.href);
    } catch (error) {
      processing = false; overlay.hidden = true; document.body.classList.remove('payment-processing'); document.body.removeAttribute('aria-busy'); background.forEach(el => el.inert = false); if (button) button.disabled = false;
      let message = $('.payment-network-error', form); if (!message) { message = document.createElement('p'); message.className = 'flash error payment-network-error'; message.setAttribute('role', 'alert'); form.prepend(message); } message.textContent = error.message; message.tabIndex = -1; message.focus();
    }
  }));
  addEventListener('pageshow', () => { processing = false; const overlay = $('#payment-overlay'); if (overlay) overlay.hidden = true; document.body.classList.remove('payment-processing'); document.body.removeAttribute('aria-busy'); $$('.workspace,.sidebar,.bottom-nav').forEach(el => el.inert = false); });

  // Native selects remain the form controls; the themed list is a keyboard-operable view.
  $$('select:not([multiple])').forEach((select, index) => {
    const wrapper = document.createElement('div'); wrapper.className = 'custom-select'; select.before(wrapper); wrapper.append(select); select.classList.add('select-native'); select.tabIndex = -1; select.setAttribute('aria-hidden', 'true');
    const trigger = document.createElement('button'); trigger.type = 'button'; trigger.className = 'select-trigger'; trigger.setAttribute('aria-haspopup', 'listbox'); trigger.setAttribute('aria-expanded', 'false');
    trigger.setAttribute('aria-label', (select.closest('label')?.childNodes[0]?.textContent || document.querySelector(`label[for="${select.id}"]`)?.textContent || select.name || 'Choose an option').trim());
    const popup = document.createElement('div'); popup.id = 'select-options-' + index; popup.className = 'select-popup'; popup.setAttribute('popover', 'auto'); popup.setAttribute('role', 'listbox'); popup.setAttribute('aria-label', trigger.getAttribute('aria-label')); trigger.setAttribute('aria-controls', popup.id); wrapper.append(trigger); document.body.append(popup);
    const supportsPopover = typeof popup.showPopover === 'function'; popup.hidden = !supportsPopover;
    let opened = false;
    const close = () => { opened = false; trigger.setAttribute('aria-expanded', 'false'); if (supportsPopover && popup.matches(':popover-open')) popup.hidePopover(); else if (!supportsPopover) popup.hidden = true; };
    function render() {
      const current = select.selectedOptions[0]; trigger.textContent = (current?.textContent || 'Choose an option') + '  ⌄'; trigger.disabled = select.disabled;
      popup.replaceChildren();
      [...select.options].filter(o => !o.hidden && !o.disabled).forEach(o => { const option = document.createElement('button'); option.type = 'button'; option.className = 'select-option'; option.setAttribute('role', 'option'); option.setAttribute('aria-selected', String(o.selected)); option.textContent = o.textContent; option.addEventListener('click', () => { select.value = o.value; select.dispatchEvent(new Event('change', {bubbles: true})); close(); trigger.focus(); render(); }); popup.append(option); });
    }
    function open() { if (opened) { close(); return; } render(); opened = true; if (supportsPopover) popup.showPopover(); else popup.hidden = false; const rect = trigger.getBoundingClientRect(); popup.style.width = rect.width + 'px'; popup.style.left = Math.max(8, Math.min(rect.left, innerWidth - rect.width - 8)) + 'px'; const below = innerHeight - rect.bottom; popup.style.top = (below < 220 && rect.top > below ? Math.max(8, rect.top - Math.min(280, popup.scrollHeight)) : rect.bottom + 6) + 'px'; trigger.setAttribute('aria-expanded', 'true'); ($('[aria-selected="true"]', popup) || $('button', popup))?.focus(); }
    trigger.addEventListener('click', open); trigger.addEventListener('keydown', e => { if (['ArrowDown','ArrowUp'].includes(e.key)) { e.preventDefault(); open(); } });
    popup.addEventListener('keydown', e => { const options = $$('button', popup), i = options.indexOf(document.activeElement); if (['ArrowDown','ArrowUp','Home','End'].includes(e.key)) { e.preventDefault(); options[e.key === 'Home' ? 0 : e.key === 'End' ? options.length - 1 : (i + (e.key === 'ArrowDown' ? 1 : -1) + options.length) % options.length]?.focus(); } else if (e.key === 'Escape') { e.preventDefault(); close(); trigger.focus(); } else if (e.key === 'Tab') close(); else if (e.key.length === 1 && /\S/.test(e.key)) { options.find(o => o.textContent.toLowerCase().startsWith(e.key.toLowerCase()))?.focus(); } });
    popup.addEventListener('toggle', e => { if (e.newState === 'closed') { opened = false; trigger.setAttribute('aria-expanded', 'false'); } });
    document.addEventListener('click', e => { if (!wrapper.contains(e.target) && !popup.contains(e.target)) close(); });
    addEventListener('resize', close); addEventListener('scroll', e => { if (!popup.contains(e.target)) close(); }, true);
    select.addEventListener('invalid', e => { e.preventDefault(); trigger.setAttribute('aria-invalid', 'true'); trigger.focus(); }); select.addEventListener('change', () => { trigger.removeAttribute('aria-invalid'); render(); });
    // Existing dependent selectors change values/options programmatically.
    let signature = ''; setInterval(() => { const next = [...select.options].map(o => [o.value,o.textContent,o.hidden,o.disabled,o.selected].join('|')).join(';') + select.disabled; if (next !== signature) { signature = next; render(); } }, 250);
    render();
  });

  // Admin explanations: opt-in suggestions from previous form submissions on this device.
  if (document.body.classList.contains('staff')) {
    $$('textarea,input[name="reason"],input[name="remark"],input[name="note"],input[name="purpose"],input[name="explanation"]').forEach((input, index) => {
      if (input.type === 'password' || input.readOnly) return;
      const key = 'oopay-suggestions-' + ($('.menu-identity small')?.textContent || 'admin') + '-' + input.name;
      const defaults = /remark|purpose/.test(input.name) ? ['Approved after reviewing eligibility', 'Additional information required', 'Does not meet the eligibility requirements'] : ['Correction after account review', 'Customer requested adjustment', 'Duplicate transaction correction', 'Classroom demonstration'];
      const box = document.createElement('div'); box.className = 'suggestion-list'; box.id = 'suggestions-' + index; (input.closest('label') || input).insertAdjacentElement('afterend', box); input.setAttribute('aria-describedby', box.id);
      const saved = read(key, []); let values = Array.isArray(saved) ? saved.filter(v => typeof v === 'string') : [];
      function render() { box.replaceChildren(); [...new Set([...values,...defaults])].filter(v => !input.value || v.toLowerCase().includes(input.value.toLowerCase())).slice(0,5).forEach(value => { const b = document.createElement('button'); b.type = 'button'; b.className = 'suggestion-chip'; b.textContent = value; b.addEventListener('click', () => { input.value = value; input.focus(); }); box.append(b); }); }
      function remember() { const value = input.value.trim(); if (value && input.checkValidity()) { values = [value,...values.filter(v => v !== value)].slice(0,12); write(key, values); } render(); } input.addEventListener('input', render); input.addEventListener('change', remember); input.form?.addEventListener('submit', e => { if (!e.defaultPrevented && input.form.checkValidity()) remember(); }); render();
    });
  }

  $$('[data-page-jump]').forEach(form => form.addEventListener('submit', e => { e.preventDefault(); const input = $('input', form); if (input.reportValidity()) location.assign(form.dataset.base + (Number(input.value) - 1)); }));
  // Tables that previously showed every row gain the same page navigation.
  $$('section.card.table-card,[data-paged-cards],[data-paged-items]').forEach((card, index) => {
    if ($('.pager', card)) return; const body = $('tbody', card); if (!body && !card.hasAttribute('data-paged-cards') && !card.hasAttribute('data-paged-items')) return; const rows = body ? [...body.rows] : [...card.children].filter(e => e.matches('section.card,article.notification-item')); if (rows.length <= 10) return;
    const pages = Math.ceil(rows.length / 10), key = 'listPage' + index; let page = Math.min(pages - 1, Math.max(0, Number(new URL(location.href).searchParams.get(key)) || 0));
    const nav = document.createElement('nav'); nav.className = 'pager'; nav.setAttribute('aria-label','Table pages'); card.append(nav);
    function render() { rows.forEach((row, i) => row.hidden = i < page * 10 || i >= (page + 1) * 10); nav.replaceChildren(); const label = document.createElement('span'); label.textContent = `${rows.length} results · Page ${page+1} of ${pages}`; nav.append(label); const controls = document.createElement('div'); controls.className = 'page-controls'; const button = (text,target,disabled=false) => { const b = document.createElement('button'); b.type = 'button'; b.className = 'page-number'; b.textContent = text; b.disabled = disabled; if (target === page && /^\d+$/.test(text)) { b.classList.add('active'); b.setAttribute('aria-current','page'); } b.addEventListener('click', () => { page = target; const url = new URL(location.href); url.searchParams.set(key,page); history.replaceState(null,'',url); render(); nav.scrollIntoView({block:'nearest'}); }); controls.append(b); };
      button('«',0,page === 0); button('Previous',page-1,page === 0); const start = Math.max(0,Math.min(page-4,pages-10)); for (let n = start; n < Math.min(pages,start+10); n++) button(String(n+1),n); button('Next',page+1,page === pages-1); button('»',pages-1,page === pages-1); nav.append(controls);
      const jump = document.createElement('form'); jump.className = 'page-jump'; const input = document.createElement('input'); input.type='number'; input.min=1; input.max=pages; input.value=page+1; input.required=true; input.setAttribute('aria-label','Jump to page'); const go = document.createElement('button'); go.className='button secondary small-button'; go.textContent='Go'; jump.append(input,go); jump.addEventListener('submit',e=>{e.preventDefault(); if (jump.checkValidity()) {page=Number(input.value)-1;render();}}); nav.append(jump);
    } render();
  });
  $('#qr-image')?.addEventListener('change', e => { $('#qr-file-label').textContent = e.target.files[0]?.name || 'Choose a QR image'; });
})();
