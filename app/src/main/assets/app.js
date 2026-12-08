(() => {
  const $ = (s, el = document) => el.querySelector(s);
  const KEY = 'hseb.sites.v1';
  const NB = window.Android || null; // the Android bridge (missing when opened in a normal browser)
  const COLORS = ['--amber', '--green', '--blue', '--red', '--cyan'];
  let sites = load();
  let activeId = null;
  let editingId = null;
  const collapsed = new Set();

  /* ---------- helpers ---------- */
  function load() {
    try {
      const raw = NB ? NB.getSites() : localStorage.getItem(KEY);
      const v = JSON.parse(raw);
      return Array.isArray(v) ? v : [];
    } catch { return []; }
  }
  function save() {
    const raw = JSON.stringify(sites);
    try { if (NB) NB.saveSites(raw); else localStorage.setItem(KEY, raw); } catch { /* storage unavailable */ }
  }
  const uid = () => Date.now().toString(36) + Math.random().toString(36).slice(2, 7);

  function h(tag, attrs = {}, ...kids) {
    const e = document.createElement(tag);
    for (const [k, v] of Object.entries(attrs)) {
      if (k === 'class') e.className = v;
      else if (k.startsWith('on')) e.addEventListener(k.slice(2), v);
      else e.setAttribute(k, v);
    }
    kids.flat().forEach((c) => e.append(c));
    return e;
  }

  function normUrl(raw) {
    let u = (raw || '').trim();
    if (!u || /\s/.test(u)) return null;
    if (!/^[a-z][a-z0-9+.-]*:\/\//i.test(u)) u = 'https://' + u;
    try { const x = new URL(u); return /^https?:$/.test(x.protocol) ? x.href : null; }
    catch { return null; }
  }
  const hostOf = (u) => { try { return new URL(u).hostname.replace(/^www\./, ''); } catch { return u; } };
  const colorFor = (cat) => COLORS[[...cat].reduce((a, c) => a + c.charCodeAt(0), 0) % COLORS.length];

  /* ---------- branding, contact links, splash ---------- */
  document.title = CONFIG.windowTitle;
  $('#brandName').textContent = CONFIG.appName;
  $('#spTag').textContent = CONFIG.tagline;
  $('#abName').textContent = CONFIG.appName;
  $('#abTag').textContent = CONFIG.tagline;
  const nm = $('#spName');
  nm.setAttribute('aria-label', CONFIG.appName);
  [...CONFIG.appName].forEach((ch, i) => {
    nm.append(h('span', { class: 'ch', style: '--i:' + i, 'aria-hidden': 'true' }, ch === ' ' ? '\u00A0' : ch));
  });
  document.querySelectorAll('[data-social]').forEach((a) => {
    const s = CONFIG[a.dataset.social];
    a.href = s.url;
    a.querySelector('span').textContent = s.handle || s.number;
  });

  function openExternal(url, fallback) {
    if (NB) NB.openExternal(url, fallback || '');
    else window.open(fallback || url, '_blank');
  }

  document.addEventListener('click', (e) => {
    const a = e.target.closest('a[data-ext]');
    if (a) { e.preventDefault(); const s = CONFIG[a.dataset.social]; openExternal(s.appUrl || s.url, s.url); }
    if (e.target.closest('[data-close]')) e.target.closest('dialog').close();
  });

  const splash = $('#splash');
  let splashGone = false;
  const hideSplash = () => {
    if (splashGone) return;
    splashGone = true;
    splash.classList.add('out');
    setTimeout(() => splash.remove(), 700);
  };
  setTimeout(hideSplash, 3800);
  splash.addEventListener('click', (e) => { if (!e.target.closest('a')) hideSplash(); });
  $('#aboutBtn').addEventListener('click', () => $('#aboutDlg').showModal());

  // Called by the Android back button: returns true if the page used the press.
  window.onAndroidBack = () => {
    if (!splashGone) { hideSplash(); return true; }
    const d = document.querySelector('dialog[open]');
    if (d) { d.close(); return true; }
    return false;
  };

  /* ---------- website list ---------- */
  function categories() {
    const m = new Map();
    sites.forEach((s) => { if (!m.has(s.category)) m.set(s.category, []); m.get(s.category).push(s); });
    return [...m.entries()].sort((a, b) => a[0].localeCompare(b[0]));
  }

  function favicon(s) {
    const img = h('img', { class: 'fav', alt: '', src: 'https://www.google.com/s2/favicons?sz=64&domain=' + encodeURIComponent(hostOf(s.url)) });
    img.addEventListener('error', () => img.replaceWith(h('span', { class: 'ph' }, (s.name[0] || '?').toUpperCase())));
    return img;
  }

  function renderList() {
    const q = $('#q').value.trim().toLowerCase();
    const box = $('#list');
    box.replaceChildren();
    if (!sites.length) {
      box.append(h('p', { class: 'note' }, 'Your list is empty. Tap "Add website" to add your first one, or "Import list" to add many at once.'));
      return;
    }
    let shown = 0;
    for (const [cat, items] of categories()) {
      const list = items.filter((s) => !q || (s.name + ' ' + s.url + ' ' + cat).toLowerCase().includes(q));
      if (!list.length) continue;
      shown++;
      const open = q || !collapsed.has(cat);
      const sec = h('section', { class: 'cat' + (open ? ' open' : '') });
      sec.style.setProperty('--c', 'var(' + colorFor(cat) + ')');
      sec.append(h('button', { class: 'cat-head', 'aria-expanded': String(!!open), onclick: () => { collapsed.has(cat) ? collapsed.delete(cat) : collapsed.add(cat); renderList(); } },
        h('span', { class: 'dot' }), h('span', { class: 'name' }, cat), h('span', { class: 'count' }, String(list.length)), h('span', { class: 'chev' }, '\u25B8')));
      const wrap = h('div', { class: 'items' });
      list.forEach((s) => {
        wrap.append(h('div', { class: 'site' + (s.id === activeId ? ' active' : '') },
          h('button', { class: 'site-main', onclick: () => openSite(s) }, favicon(s), h('span', { class: 'n' }, s.name)),
          h('div', { class: 'acts' },
            h('button', { 'aria-label': 'Edit ' + s.name, onclick: () => openSiteDialog(s) }, '\u270E'),
            h('button', { 'aria-label': 'Remove ' + s.name, onclick: () => removeSite(s) }, '\u00D7'))));
      });
      sec.append(wrap);
      box.append(sec);
    }
    if (!shown) box.append(h('p', { class: 'note' }, 'No websites match your search.'));
  }

  function renderReturn() {
    const s = sites.find((x) => x.id === activeId);
    $('#retBtn').classList.toggle('hidden', !s);
    if (s) $('#retName').textContent = s.name;
  }

  function openSite(s) {
    activeId = s.id;
    if (NB) NB.openSite(s.name, s.url);
    renderList();
    renderReturn();
  }
  $('#retBtn').addEventListener('click', () => { if (NB) NB.returnToSite(); });

  /* ---------- add / edit website ---------- */
  const siteDlg = $('#siteDlg');
  function fillCategories(selected) {
    const cats = [...new Set(sites.map((x) => x.category))].sort((a, b) => a.localeCompare(b));
    const sel = $('#fCat');
    sel.replaceChildren(...cats.map((c) => h('option', { value: c }, c)), h('option', { value: '__new' }, '+ New category...'));
    sel.value = selected && cats.includes(selected) ? selected : (cats[0] || '__new');
    toggleNew();
  }
  function toggleNew() { $('#fNewWrap').classList.toggle('hidden', $('#fCat').value !== '__new'); }
  $('#fCat').addEventListener('change', () => { toggleNew(); if (!$('#fNewWrap').classList.contains('hidden')) $('#fNew').focus(); });

  function openSiteDialog(s) {
    editingId = s ? s.id : null;
    $('#siteTitle').textContent = s ? 'Edit website' : 'Add website';
    $('#fName').value = s ? s.name : '';
    $('#fUrl').value = s ? s.url : '';
    $('#fNew').value = '';
    $('#siteErr').textContent = '';
    const current = sites.find((x) => x.id === activeId);
    fillCategories(s ? s.category : current && current.category);
    siteDlg.showModal();
  }

  $('#siteForm').addEventListener('submit', (e) => {
    e.preventDefault();
    const err = (m) => { $('#siteErr').textContent = m; };
    const name = $('#fName').value.trim();
    const url = normUrl($('#fUrl').value);
    const category = $('#fCat').value === '__new' ? $('#fNew').value.trim() : $('#fCat').value;
    if (!name) return err('Enter a website name.');
    if (!url) return err('Enter a valid web address, like example.com.');
    if (!category) return err('Choose a category or type a new one.');
    if (editingId) {
      const s = sites.find((x) => x.id === editingId);
      const urlChanged = s.url !== url;
      Object.assign(s, { name, url, category });
      if (activeId === s.id) {
        if (urlChanged) { activeId = null; if (NB) NB.clearSite(); }
        else if (NB) NB.setSiteInfo(name, url);
      }
    } else {
      sites.push({ id: uid(), name, url, category });
    }
    collapsed.delete(category);
    save();
    siteDlg.close();
    renderList();
    renderReturn();
  });

  // WebView cannot show confirm() boxes, so removal uses its own dialog.
  let pendingRemove = null;
  function removeSite(s) {
    pendingRemove = s;
    $('#cfmText').textContent = '"' + s.name + '" will be removed from your list.';
    $('#cfmDlg').showModal();
  }
  $('#cfmYes').addEventListener('click', () => {
    const s = pendingRemove;
    pendingRemove = null;
    $('#cfmDlg').close();
    if (!s) return;
    sites = sites.filter((x) => x.id !== s.id);
    if (activeId === s.id) { activeId = null; if (NB) NB.clearSite(); }
    save();
    renderList();
    renderReturn();
  });

  /* ---------- import list ---------- */
  const impDlg = $('#impDlg');
  function openImport() {
    $('#impMsg').textContent = '';
    $('#impMsg').classList.remove('ok');
    impDlg.showModal();
  }

  $('#impForm').addEventListener('submit', (e) => {
    e.preventDefault();
    const bad = [];
    let added = 0;
    $('#impText').value.split(/\r?\n/).forEach((raw, i) => {
      const line = raw.trim();
      if (!line || line.startsWith('#')) return;
      const p = line.split('|').map((x) => x.trim());
      const url = normUrl(p.length === 1 ? p[0] : p[1]);
      if (!url) { bad.push(i + 1); return; }
      const name = (p.length > 1 && p[0]) || hostOf(url);
      const category = (p.length > 2 && p[2]) || 'General';
      if (sites.some((s) => s.url === url && s.category === category)) return;
      sites.push({ id: uid(), name, url, category });
      collapsed.delete(category);
      added++;
    });
    save();
    renderList();
    const msg = $('#impMsg');
    msg.classList.toggle('ok', !bad.length);
    msg.textContent = 'Added ' + added + ' website' + (added === 1 ? '' : 's') + '.' + (bad.length ? ' Skipped line ' + bad.join(', ') + ': check the web address.' : '');
    if (!bad.length && added) { $('#impText').value = ''; setTimeout(() => impDlg.close(), 900); }
  });

  /* ---------- wiring ---------- */
  $('#bAdd').addEventListener('click', () => openSiteDialog());
  $('#bImport').addEventListener('click', openImport);
  $('#q').addEventListener('input', renderList);

  renderList();
  renderReturn();
})();
