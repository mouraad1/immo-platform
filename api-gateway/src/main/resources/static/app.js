'use strict';
/* ImmoAgence – interface web (SPA vanilla JS) : tout passe par l'API Gateway (même origine, /api/...) */
const S = { token: localStorage.getItem('t'), user: JSON.parse(localStorage.getItem('u') || 'null') };
const $ = s => document.querySelector(s);
const staff = () => !!S.user && ['ADMIN', 'AGENT'].includes(S.user.role);
const fmt = n => new Intl.NumberFormat('fr-MA').format(n);
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const dt = v => v ? new Date(v).toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' }) : '';
const LBL = s => s ? String(s).replace(/_/g, ' ').toLowerCase().replace(/^./, c => c.toUpperCase()) : '';
const get = (o, p) => p.split('.').reduce((a, k) => a?.[k], o);
const TYPES = ['APPARTEMENT', 'VILLA', 'MAISON', 'RIAD', 'TERRAIN', 'LOCAL_COMMERCIAL', 'BUREAU'];
const ICON = { APPARTEMENT: '🏢', VILLA: '🏡', MAISON: '🏠', RIAD: '🕌', TERRAIN: '🌄', LOCAL_COMMERCIAL: '🏪', BUREAU: '💼' };
const PSTAT = ['DISPONIBLE', 'RESERVE', 'LOUE', 'VENDU'], VST = ['EN_ATTENTE', 'CONFIRMEE', 'ANNULEE', 'EFFECTUEE'], RST = ['NOUVELLE', 'EN_COURS', 'TRAITEE', 'CLOTUREE'];
const PC = { DISPONIBLE: 'ok', CONFIRMEE: 'ok', EFFECTUEE: 'ok', TRAITEE: 'ok', ACTIVE: 'ok', EN_ATTENTE: 'warn', NOUVELLE: 'warn', EN_COURS: 'warn', RESERVE: 'warn', ANNULEE: 'bad', ARCHIVEE: 'bad', VENDU: 'bad', LOUE: 'bad' };
const pill = s => `<span class="pill ${PC[s] || ''}">${LBL(s)}</span>`;

function toast(m, err) { const t = $('#toast'); t.textContent = m; t.className = err ? 'err' : ''; t.style.display = 'block'; clearTimeout(toast.h); toast.h = setTimeout(() => t.style.display = 'none', 3800); }
async function api(url, method = 'GET', body) {
  const h = {}, isF = body instanceof FormData; if (body && !isF) h['Content-Type'] = 'application/json'; if (S.token) h.Authorization = 'Bearer ' + S.token;
  const r = await fetch(url, { method, headers: h, body: body ? (isF ? body : JSON.stringify(body)) : undefined });
  const t = await r.text(); let j = null; try { j = t ? JSON.parse(t) : null; } catch { }
  if (!r.ok) { if (r.status === 401 && S.token) logout(true); throw new Error(j?.message || 'Erreur ' + r.status); }
  return j;
}
function openModal(html, small) { $('#mbody').innerHTML = html; $('.box').className = 'box' + (small ? ' sm' : ''); $('#modal').classList.remove('hidden'); }
function closeModal() { $('#modal').classList.add('hidden'); }
$('#modal').addEventListener('click', e => { if (e.target.id === 'modal') closeModal(); });
document.addEventListener('keydown', e => { if (e.key === 'Escape') closeModal(); });

/* ---------- composants ---------- */
function fld({ k, l, t = 'text', v = '', req, o, full }) {
  const a = `name="${k}" ${req ? 'required' : ''}`;
  if (o) return `<label class="fld">${l}<select ${a}>${o.map(x => { const [val, txt] = Array.isArray(x) ? x : [x, LBL(x)]; return `<option value="${esc(val)}" ${String(v) === String(val) ? 'selected' : ''}>${esc(txt)}</option>`; }).join('')}</select></label>`;
  if (t === 'textarea') return `<label class="fld full">${l}<textarea ${a}>${esc(v)}</textarea></label>`;
  return `<label class="fld">${l}<input type="${t}" ${a} value="${esc(v)}" ${t === 'number' ? 'step="any" min="0"' : ''}></label>`;
}
function tbl(rows, cols, act) {
  if (!rows.length) return '<div class="empty">Rien à afficher pour le moment.</div>';
  return `<div class="scroll"><table><thead><tr>${cols.map(c => `<th>${c[1]}</th>`).join('')}${act ? '<th></th>' : ''}</tr></thead><tbody>${rows.map(r =>
    `<tr>${cols.map(c => `<td>${c[2] ? c[2](get(r, c[0]), r) : esc(get(r, c[0]))}</td>`).join('')}${act ? `<td><div class="acts">${act(r)}</div></td>` : ''}</tr>`).join('')}</tbody></table></div>`;
}

/* ---------- navigation ---------- */
function nav() {
  $('#nav').innerHTML = '<a href="#/">Annonces</a>' + (S.user
    ? (staff() ? '<a href="#/admin">Espace agence</a>' : '') + '<a href="#/me">Mon espace</a><button onclick="logout()">Déconnexion (' + esc(S.user.fullName.split(' ')[0]) + ')</button>'
    : '<button onclick="authModal()">Créer un compte</button><button class="cta" onclick="authModal()">Connexion</button>');
}
function route() { nav(); const h = location.hash || '#/'; if (h === '#/me') return mine(); if (h === '#/admin') return admin(); home(); }
function logout(expired) { S.token = S.user = null; localStorage.removeItem('t'); localStorage.removeItem('u'); location.hash = '#/'; route(); toast(expired ? 'Session expirée, reconnectez-vous.' : 'Vous êtes déconnecté.'); }
function authModal(reg) {
  openModal(`<h2 style="margin-top:0">${reg ? 'Créer un compte' : 'Connexion'}</h2><form onsubmit="doAuth(event,${!!reg})">${reg ? fld({ k: 'fullName', l: 'Nom complet', req: 1 }) + fld({ k: 'phone', l: 'Téléphone' }) : ''}${fld({ k: 'email', l: 'Email', t: 'email', req: 1 })}${fld({ k: 'password', l: 'Mot de passe (6 caractères min.)', t: 'password', req: 1 })}<button class="btn" style="width:100%">${reg ? 'Créer mon compte' : 'Se connecter'}</button></form>
  <p class="meta">${reg ? 'Déjà inscrit ?' : 'Pas encore de compte ?'} <a href="#" onclick="authModal(${!reg});return false">${reg ? 'Se connecter' : 'Créer un compte'}</a></p>${reg ? '' : '<p class="meta">Démo : agent@immo.ma / agent123 · client@immo.ma / client123</p>'}`, 1);
}
async function doAuth(e, reg) {
  e.preventDefault();
  try {
    const r = await api(reg ? '/api/auth/register' : '/api/auth/login', 'POST', Object.fromEntries(new FormData(e.target)));
    S.token = r.token; S.user = r.user; localStorage.setItem('t', r.token); localStorage.setItem('u', JSON.stringify(r.user));
    closeModal(); route(); toast('Bienvenue ' + r.user.fullName);
  } catch (er) { toast(er.message, 1); }
}

/* ---------- accueil : recherche d'annonces ---------- */
let F = { transaction: 'LOCATION' };
const fallback = t => '/img/' + String(t || 'maison').toLowerCase() + '.svg';
const pics = l => (l.images && l.images.length) ? l.images : [l.imageUrl || fallback(l.propertyType)];
const img = l => `<img src="${esc(pics(l)[0])}" alt="${esc(LBL(l.propertyType))} à ${esc(l.city)}" loading="lazy" onerror="this.onerror=null;this.src='${fallback(l.propertyType)}'">`;
const priceH = l => `${fmt(l.price)} MAD${l.transactionType === 'LOCATION' ? ' <small>/ mois</small>' : ''}`;
function readF() { F.city = $('#city').value; F.type = $('#type').value; F.maxPrice = $('#maxPrice').value; F.minRooms = $('#minRooms').value; }
function setTx(v) { readF(); F.transaction = v; home(); }
function home() {
  $('#app').innerHTML = `<section class="hero"><h1>Trouvez votre bien au Maroc</h1><p>Appartements, villas, riads, terrains : à louer ou à acheter.</p>
  <div class="tabs" role="group" aria-label="Type de transaction"><button aria-pressed="${F.transaction === 'LOCATION'}" onclick="setTx('LOCATION')">Louer</button><button aria-pressed="${F.transaction === 'VENTE'}" onclick="setTx('VENTE')">Acheter</button></div>
  <form class="filters" onsubmit="event.preventDefault();search()">
   <div><label for="city">Ville</label><input id="city" placeholder="Agadir, Casablanca…" value="${esc(F.city || '')}"></div>
   <div><label for="type">Type de bien</label><select id="type"><option value="">Tous</option>${TYPES.map(t => `<option value="${t}" ${F.type === t ? 'selected' : ''}>${LBL(t)}</option>`).join('')}</select></div>
   <div><label for="maxPrice">Budget max (MAD)</label><input id="maxPrice" type="number" min="0" value="${F.maxPrice || ''}"></div>
   <div><label for="minRooms">Chambres min.</label><select id="minRooms">${[['', 'Indifférent'], [1, '1+'], [2, '2+'], [3, '3+'], [4, '4+']].map(([v, t]) => `<option value="${v}" ${String(F.minRooms || '') === String(v) ? 'selected' : ''}>${t}</option>`).join('')}</select></div>
   <button class="btn">Rechercher</button></form></section>
  <div id="res"></div>
  <div class="row"><span class="meta">Vous ne trouvez pas le bien idéal ?</span><button class="btn ghost" onclick="openModal('<h2 style=&quot;margin-top:0&quot;>Décrire ma recherche</h2>'+reqForm(null))">Décrire ma recherche</button></div>`;
  search();
}
async function search() {
  readF(); const p = new URLSearchParams();
  [['city', F.city], ['type', F.type], ['transaction', F.transaction], ['maxPrice', F.maxPrice], ['minRooms', F.minRooms]].forEach(([k, v]) => v && p.append(k, v));
  try {
    const l = await api('/api/listings?' + p);
    $('#res').innerHTML = `<div class="row"><h2>${l.length} annonce${l.length > 1 ? 's' : ''}</h2></div><div class="grid">${l.length ? l.map(card).join('') : '<div class="empty">Aucune annonce ne correspond. Essayez une autre ville ou un budget plus large.</div>'}</div>`;
  } catch (e) { $('#res').innerHTML = `<div class="empty">${esc(e.message)}</div>`; }
}
const card = l => `<button class="card" onclick="detail(${l.id})"><div class="ph"><span class="badge ${l.transactionType === 'VENTE' ? 'v' : ''}">${l.transactionType === 'VENTE' ? 'À vendre' : 'À louer'}</span>${img(l)}</div>
  <div class="cb"><div class="price">${priceH(l)}</div><h3>${esc(l.title)}</h3><div class="meta">${esc(l.district ? l.district + ', ' : '')}${esc(l.city)}</div><div class="meta">${l.rooms ?? '-'} ch. – ${l.surface} m²</div></div></button>`;

/* ---------- détail, visite, demande ---------- */
async function detail(id) {
  let l; try { l = await api('/api/listings/' + id); } catch (e) { return toast(e.message, 1); }
  openModal(`<div class="detail"><img id="gmain" class="main" src="${esc(pics(l)[0])}" alt="${esc(l.title)}" onerror="this.onerror=null;this.src='${fallback(l.propertyType)}'">${pics(l).length > 1 ? `<div class="thumbs">${pics(l).map(u => `<img src="${esc(u)}" alt="Photo du bien" loading="lazy" onclick="$('#gmain').src=this.src">`).join('')}</div>` : ''}<div class="price">${priceH(l)}</div><h2 style="margin:4px 0">${esc(l.title)}</h2>
  <div class="meta">${esc(l.district ? l.district + ', ' : '')}${esc(l.city)} – ${LBL(l.propertyType)}</div>
  <div class="specs"><span>🛏 ${l.rooms ?? '-'} chambres</span><span>🛁 ${l.bathrooms ?? '-'} salles de bain</span><span>📐 ${l.surface} m²</span></div><p>${esc(l.description || '')}</p>
  <div class="panel"><h4>Planifier une visite</h4>${S.user ? `<form onsubmit="sendVisit(event,${l.id})"><div class="two">${fld({ k: 'visitDate', l: 'Date et heure', t: 'datetime-local', req: 1 })}${fld({ k: 'clientPhone', l: 'Téléphone', v: S.user.phone, req: 1 })}</div>${fld({ k: 'notes', l: 'Remarque (facultatif)' })}<button class="btn">Réserver la visite</button></form>` : '<p class="meta">Connectez-vous pour réserver un créneau de visite.</p><button class="btn" onclick="authModal()">Se connecter</button>'}</div>
  <div class="panel"><h4>Contacter l’agence</h4>${reqForm(l)}</div></div>`);
}
const reqForm = l => `<form onsubmit="sendReq(event,${l ? l.id : 'null'})">${fld({ k: 'type', l: 'Objet', o: l ? ['INFORMATION', 'VISITE', 'OFFRE'] : ['RECHERCHE'] })}<div class="two">${fld({ k: 'name', l: 'Nom', v: S.user?.fullName, req: 1 })}${fld({ k: 'email', l: 'Email', t: 'email', v: S.user?.email, req: 1 })}</div>${fld({ k: 'phone', l: 'Téléphone', v: S.user?.phone })}${fld({ k: 'message', l: l ? 'Votre message' : 'Décrivez le bien recherché (ville, budget, surface…)', t: 'textarea', req: 1 })}<button class="btn">Envoyer la demande</button></form>`;
async function sendVisit(e, id) {
  e.preventDefault(); const o = Object.fromEntries(new FormData(e.target)); o.listingId = id; o.clientName = S.user.fullName;
  try { await api('/api/visits', 'POST', o); closeModal(); toast('Visite demandée. L’agence la confirmera bientôt.'); } catch (er) { toast(er.message, 1); }
}
async function sendReq(e, id) {
  e.preventDefault(); const o = Object.fromEntries(new FormData(e.target)); o.listingId = id;
  try { await api('/api/requests', 'POST', o); closeModal(); toast('Demande envoyée. L’agence vous répondra rapidement.'); } catch (er) { toast(er.message, 1); }
}

/* ---------- espace client ---------- */
async function mine() {
  if (!S.user) { location.hash = '#/'; return authModal(); }
  try {
    const [v, r] = await Promise.all([api('/api/visits'), api('/api/requests/mine')]);
    $('#app').innerHTML = `<div class="row"><h2>Mes visites</h2></div>${tbl(v, [['listingTitle', 'Annonce'], ['visitDate', 'Date', dt], ['status', 'Statut', pill]], x => ['ANNULEE', 'EFFECTUEE'].includes(x.status) ? '' : `<button class="btn sm red" onclick="cancelVisit(${x.id})">Annuler</button>`)}
    <div class="row"><h2>Mes demandes</h2></div>${tbl(r, [['listingTitle', 'Annonce', v => esc(v || 'Recherche générale')], ['type', 'Objet', LBL], ['message', 'Message'], ['status', 'Statut', pill], ['agentNote', 'Réponse de l’agence']], x => `<button class="btn sm red" onclick="delReq(${x.id})">Supprimer</button>`)}`;
  } catch (e) { toast(e.message, 1); }
}
async function delReq(id) { if (!confirm('Supprimer définitivement cette demande ?')) return; try { await api(`/api/requests/mine/${id}`, 'DELETE'); toast('Demande supprimée'); mine(); } catch (e) { toast(e.message, 1); } }
async function cancelVisit(id) { try { await api(`/api/visits/${id}/cancel`, 'PATCH'); toast('Visite annulée'); mine(); } catch (e) { toast(e.message, 1); } }

/* ---------- espace agence ---------- */
const CFG = {
  listings: {
    title: 'Annonces', url: '/api/listings', list: '/api/listings?all=true', add: 'Publier une annonce',
    cols: [['title', 'Titre'], ['transactionType', 'Transaction', LBL], ['price', 'Prix', v => fmt(v) + ' MAD'], ['city', 'Ville'], ['images', 'Photos', v => (v || []).length], ['status', 'Statut', pill]],
    photos: 1,
    xa: r => `<button class="btn sm ghost" onclick="lstatus(${r.id},'${r.status === 'ACTIVE' ? 'ARCHIVEE' : 'ACTIVE'}')">${r.status === 'ACTIVE' ? 'Archiver' : 'Réactiver'}</button>`,
    f: async e => [...(e ? [] : [{ k: 'propertyId', l: 'Bien à publier', n: 1, req: 1, o: (await api('/api/properties')).map(p => [p.id, `${p.title} – ${p.city}`]) }]),
      { k: 'transactionType', l: 'Transaction', o: ['LOCATION', 'VENTE'] }, { k: 'price', l: 'Prix (MAD)', t: 'number', req: 1 }, { k: 'title', l: 'Titre (facultatif)' }, { k: 'description', l: 'Description', t: 'textarea' }]
  },
  properties: {
    title: 'Biens immobiliers', url: '/api/properties', add: 'Ajouter un bien',
    cols: [['title', 'Titre'], ['type', 'Type', LBL], ['city', 'Ville'], ['surface', 'm²'], ['status', 'Statut', pill], ['owner.fullName', 'Propriétaire']],
    f: async () => [{ k: 'title', l: 'Titre', req: 1 }, { k: 'type', l: 'Type de bien', o: TYPES }, { k: 'city', l: 'Ville', req: 1 }, { k: 'district', l: 'Quartier' }, { k: 'address', l: 'Adresse' },
      { k: 'surface', l: 'Surface (m²)', t: 'number', req: 1 }, { k: 'rooms', l: 'Chambres', t: 'number' }, { k: 'bathrooms', l: 'Salles de bain', t: 'number' },
      { k: 'ownerId', l: 'Propriétaire', n: 1, req: 1, o: (await api('/api/owners')).map(o => [o.id, o.fullName]) }, { k: 'status', l: 'Statut', o: PSTAT },
      { k: 'imageUrl', l: 'URL de la photo', t: 'url' }, { k: 'description', l: 'Description', t: 'textarea' }]
  },
  owners: {
    title: 'Propriétaires', url: '/api/owners', add: 'Ajouter un propriétaire',
    cols: [['fullName', 'Nom'], ['phone', 'Téléphone'], ['email', 'Email'], ['cin', 'CIN'], ['address', 'Adresse']],
    f: async () => [{ k: 'fullName', l: 'Nom complet', req: 1 }, { k: 'phone', l: 'Téléphone', req: 1 }, { k: 'email', l: 'Email', t: 'email' }, { k: 'cin', l: 'CIN' }, { k: 'address', l: 'Adresse' }]
  },
  users: {
    title: 'Utilisateurs', url: '/api/auth/users', add: 'Créer un compte', noEdit: 1,
    cols: [['fullName', 'Nom'], ['email', 'Email'], ['phone', 'Téléphone'], ['role', 'Rôle', LBL]],
    f: async () => [{ k: 'fullName', l: 'Nom complet', req: 1 }, { k: 'email', l: 'Email', t: 'email', req: 1 }, { k: 'password', l: 'Mot de passe', t: 'password', req: 1 }, { k: 'phone', l: 'Téléphone' }, { k: 'role', l: 'Rôle', o: ['AGENT', 'CLIENT', 'ADMIN'] }]
  }
};
let T = 'listings';
function admin() {
  if (!staff()) { location.hash = '#/'; return authModal(); }
  const tabs = [['listings', 'Annonces'], ['properties', 'Biens'], ['owners', 'Propriétaires'], ['visits', 'Visites'], ['requests', 'Demandes'], ...(S.user.role === 'ADMIN' ? [['users', 'Utilisateurs']] : [])];
  $('#app').innerHTML = `<div class="tabbar" role="tablist">${tabs.map(([k, l]) => `<button role="tab" aria-selected="${k === T}" onclick="T='${k}';admin()">${l}</button>`).join('')}</div><div id="adm"></div>`;
  (T === 'visits' ? visitsTab : T === 'requests' ? requestsTab : () => crud(T))().catch(e => toast(e.message, 1));
}
async function crud(n) {
  const c = CFG[n], rows = await api(c.list || c.url);
  $('#adm').innerHTML = `<div class="row"><h2>${c.title}</h2><button class="btn" onclick="openForm('${n}')">${c.add}</button></div>` +
    tbl(rows, c.cols, r => `${c.xa ? c.xa(r) : ''}${c.noEdit ? '' : `<button class="btn sm ghost" onclick="openForm('${n}',${r.id})">Modifier</button>`}<button class="btn sm red" onclick="del('${n}',${r.id})">Supprimer</button>`);
}
async function openForm(n, id) {
  try {
    const c = CFG[n], row = id ? await api(c.url + '/' + id) : {}, f = await c.f(!!id); window._f = f;
    openModal(`<h2 style="margin-top:0">${id ? 'Modifier' : c.add}</h2><form onsubmit="save(event,'${n}',${id || 'null'})"><div class="two">${f.map(x => fld({ ...x, v: row[x.k] ?? '' })).join('')}${c.photos ? photoField(id, row.images) : ''}</div><button class="btn">Enregistrer</button></form>`);
  } catch (e) { toast(e.message, 1); }
}
async function save(e, n, id) {
  e.preventDefault(); const c = CFG[n], fd = new FormData(e.target), o = {};
  window._f.forEach(x => { const v = fd.get(x.k); o[x.k] = v === '' || v === null ? null : (x.t === 'number' || x.n ? Number(v) : v); });
  const files = c.photos ? [...e.target.photos.files] : [];
  if (files.some(f => f.size > 10 * 1024 * 1024)) return toast('Chaque photo doit faire moins de 10 Mo', 1);
  let r;
  try { r = await api(id ? `${c.url}/${id}` : c.url, id ? 'PUT' : 'POST', o); } catch (er) { return toast(er.message, 1); }
  if (files.length) {
    const fdp = new FormData(); files.forEach(f => fdp.append('files', f));
    try { await api(`${c.url}/${r.id}/images`, 'POST', fdp); }
    catch (er) { closeModal(); admin(); return toast('Enregistré, mais l’envoi des photos a échoué : ' + er.message, 1); }
  }
  closeModal(); toast('Enregistré'); admin();
}
function photoField(id, imgs) {
  return `<div class="fld full"><label for="photos">Photos de l’annonce (plusieurs possibles, 10 Mo max chacune)</label><input id="photos" type="file" name="photos" accept="image/jpeg,image/png,image/webp,image/gif" multiple>
  ${imgs && imgs.length ? `<div class="thumbs edit">${imgs.map(u => `<span class="it"><img src="${esc(u)}" alt="Photo"><button type="button" aria-label="Supprimer cette photo" onclick="rmImg(${id},'${esc(u)}')">×</button></span>`).join('')}</div>` : ''}</div>`;
}
async function rmImg(id, url) {
  if (!confirm('Supprimer cette photo ?')) return;
  try { await api(`/api/listings/${id}/images?url=${encodeURIComponent(url)}`, 'DELETE'); admin(); openForm('listings', id); } catch (e) { toast(e.message, 1); }
}
async function del(n, id) { if (!confirm('Supprimer cet élément ?')) return; try { await api(`${CFG[n].url}/${id}`, 'DELETE'); toast('Supprimé'); admin(); } catch (e) { toast(e.message, 1); } }
async function lstatus(id, v) { try { await api(`/api/listings/${id}/status?value=${v}`, 'PATCH'); admin(); } catch (e) { toast(e.message, 1); } }
async function visitsTab() {
  const v = await api('/api/visits');
  $('#adm').innerHTML = `<div class="row"><h2>Visites</h2></div>` + tbl(v, [['listingTitle', 'Annonce'], ['clientName', 'Client'], ['clientPhone', 'Téléphone'], ['visitDate', 'Date', dt], ['notes', 'Remarque']],
    r => `<select aria-label="Statut de la visite" onchange="vstatus(${r.id},this.value)">${VST.map(s => `<option value="${s}" ${s === r.status ? 'selected' : ''}>${LBL(s)}</option>`).join('')}</select>`);
}
async function vstatus(id, v) { try { await api(`/api/visits/${id}/status?value=${v}`, 'PATCH'); toast('Statut mis à jour'); } catch (e) { toast(e.message, 1); } }
async function requestsTab() {
  const r = await api('/api/requests');
  $('#adm').innerHTML = `<div class="row"><h2>Demandes clients</h2></div>` + tbl(r, [['createdAt', 'Reçue le', dt], ['type', 'Objet', LBL], ['name', 'Contact', (v, x) => `${esc(v)}<br><span class="meta">${esc(x.email)} ${esc(x.phone || '')}</span>`], ['listingTitle', 'Annonce', v => esc(v || 'Recherche générale')], ['message', 'Message']],
    x => `<select id="st-${x.id}" aria-label="Statut">${RST.map(s => `<option value="${s}" ${s === x.status ? 'selected' : ''}>${LBL(s)}</option>`).join('')}</select><input id="nt-${x.id}" aria-label="Note" placeholder="Note pour le client" value="${esc(x.agentNote || '')}"><button class="btn sm" onclick="rsave(${x.id})">Enregistrer</button>`);
}
async function rsave(id) { try { await api('/api/requests/' + id, 'PATCH', { status: $('#st-' + id).value, agentNote: $('#nt-' + id).value }); toast('Demande mise à jour'); } catch (e) { toast(e.message, 1); } }

addEventListener('hashchange', route);
route();
