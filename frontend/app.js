'use strict';

/* ---------- Configuración ---------- */
const DEFAULTS = {
  clientes: 'http://localhost:8080',
  planes: 'http://localhost:8081',
  productos: 'http://localhost:8082',
};
const STORAGE_KEY = 'claro-consola-urls';
const config = { ...DEFAULTS, ...JSON.parse(localStorage.getItem(STORAGE_KEY) || '{}') };
const base = (svc) => config[svc].replace(/\/+$/, '');

const $ = (sel, root = document) => root.querySelector(sel);
const $$ = (sel, root = document) => [...root.querySelectorAll(sel)];
const el = (tag, props = {}, ...children) => {
  const node = document.createElement(tag);
  Object.assign(node, props);
  for (const c of children) node.append(c instanceof Node ? c : String(c ?? ''));
  return node;
};

const configForm = $('#config');
for (const [k, v] of Object.entries(config)) configForm.elements[k].value = v;
configForm.addEventListener('change', () => {
  for (const k of Object.keys(DEFAULTS)) config[k] = configForm.elements[k].value.trim() || DEFAULTS[k];
  localStorage.setItem(STORAGE_KEY, JSON.stringify(config));
});

/* ---------- Pestañas ---------- */
$$('.tabs button').forEach((tab) => tab.addEventListener('click', () => {
  $$('.tabs button').forEach((t) => t.setAttribute('aria-selected', String(t === tab)));
  $$('[data-panel]').forEach((p) => { p.hidden = p.dataset.panel !== tab.dataset.tab; });
}));

/* ---------- Cliente HTTP con registro ---------- */
const requestLog = [];

async function call(svc, method, path, { json, xml, headers = {}, quiet = false } = {}) {
  const url = base(svc) + path;
  const init = { method, headers: { ...headers } };
  let requestBody = null;
  if (json !== undefined) {
    init.headers['Content-Type'] = 'application/json';
    init.body = requestBody = typeof json === 'string' ? json : JSON.stringify(json);
  } else if (xml !== undefined) {
    init.headers['Content-Type'] = 'text/xml; charset=utf-8';
    init.body = requestBody = xml;
  }
  const started = performance.now();
  let result;
  try {
    const res = await fetch(url, init);
    const text = await res.text();
    let data = text;
    if ((res.headers.get('content-type') || '').includes('json')) {
      try { data = JSON.parse(text); } catch { /* cuerpo no JSON (p. ej. error de Jackson) */ }
    }
    result = { ok: res.ok, status: res.status, data, text, contentType: res.headers.get('content-type') || '' };
  } catch (err) {
    result = { ok: false, status: 0, data: null, text: `No se pudo conectar: ${err.message}. ¿Está el servicio en ejecución y la URL es correcta?`, contentType: '' };
  }
  result.ms = Math.round(performance.now() - started);
  const entry = { method, url, requestBody, ...result };
  requestLog.unshift(entry);
  if (requestLog.length > 50) requestLog.pop();
  if (!quiet) showResponse(entry);
  renderLog();
  return result;
}

const statusClass = (s) => `badge s${String(s)[0] || 0}`;
const statusText = (s) => (s === 0 ? 'ERR' : s);

function pretty(text, contentType) {
  if (!text) return '(sin cuerpo)';
  if (contentType.includes('json')) {
    try { return JSON.stringify(JSON.parse(text), null, 2); } catch { return text; }
  }
  if (contentType.includes('xml') || text.trimStart().startsWith('<')) {
    let depth = 0;
    return text.replace(/>\s*</g, '>\n<').split('\n').map((line) => {
      if (/^<\//.test(line)) depth = Math.max(depth - 1, 0);
      const out = '  '.repeat(depth) + line;
      if (/^<[^!?/][^>]*[^/]>$/.test(line) && !/<\/[^>]+>$/.test(line)) depth++;
      return out;
    }).join('\n');
  }
  return text;
}

function showResponse(e) {
  const box = $('#response');
  box.classList.remove('empty');
  box.replaceChildren(
    el('div', { className: 'line' },
      el('span', { className: statusClass(e.status) }, statusText(e.status)),
      el('strong', {}, e.method),
      el('span', { className: 'url' }, e.url),
      el('span', { className: 'time' }, `${e.ms} ms`)),
    ...(e.requestBody ? [el('div', { className: 'label' }, 'Solicitud'), el('pre', {}, pretty(e.requestBody, e.requestBody.trimStart().startsWith('<') ? 'xml' : 'json'))] : []),
    el('div', { className: 'label' }, `Respuesta${e.contentType ? ` · ${e.contentType}` : ''}`),
    el('pre', {}, pretty(e.text, e.contentType)),
  );
}

function renderLog() {
  $('#log').replaceChildren(...requestLog.map((e) => {
    const li = el('li', { title: e.url },
      el('span', { className: statusClass(e.status) }, statusText(e.status)),
      el('span', { className: 'm' }, e.method),
      el('span', { className: 'u' }, e.url.replace(/^https?:\/\/[^/]+/, '')));
    li.addEventListener('click', () => showResponse(e));
    return li;
  }));
}
$('#clear-log').addEventListener('click', () => {
  requestLog.length = 0; renderLog();
  const box = $('#response'); box.className = 'response empty'; box.textContent = 'Aún no se ha enviado ninguna solicitud.';
});

function busy(button, fn) {
  return async (ev) => {
    ev?.preventDefault?.();
    button.disabled = true;
    try { await fn(ev); } finally { button.disabled = false; }
  };
}

/* ---------- Salud ---------- */
async function checkHealth() {
  const checks = [
    ['Clientes', 'clientes', '/health/ready'],
    ['Planes', 'planes', '/api/planes'],
    ['Productos', 'productos', '/health/live'],
  ];
  const list = $('#health');
  list.replaceChildren(...checks.map(([name]) => el('li', {}, `${name}: …`)));
  await Promise.all(checks.map(async ([name, svc, path], i) => {
    const r = await call(svc, 'GET', path, { quiet: true });
    list.children[i].textContent = `${name}: ${r.ok ? 'disponible' : `no disponible (${statusText(r.status)})`}`;
    list.children[i].className = r.ok ? 'up' : 'down';
  }));
}
$('#check-health').addEventListener('click', busy($('#check-health'), checkHealth));

/* ---------- Clientes ---------- */
const form = $('#cliente-form');
const formData = () => ({
  nombre: form.elements.nombre.value,
  email: form.elements.email.value,
  pais: form.elements.pais.value,
});
function resetForm() {
  form.reset();
  form.elements.id.value = '';
  $('#cliente-submit').textContent = 'Crear cliente';
  $('#cliente-cancel').hidden = true;
}
$('#cliente-cancel').addEventListener('click', resetForm);

async function loadClientes() {
  const r = await call('clientes', 'GET', '/api/clientes');
  const body = $('#clientes-body');
  if (!r.ok || !Array.isArray(r.data)) {
    body.replaceChildren(el('tr', {}, el('td', { colSpan: 5, className: 'muted' }, 'No se pudo cargar la lista. Revise la respuesta.')));
    return;
  }
  if (!r.data.length) {
    body.replaceChildren(el('tr', {}, el('td', { colSpan: 5, className: 'muted' }, 'No hay clientes registrados.')));
    return;
  }
  body.replaceChildren(...r.data.map((c) => {
    const edit = el('button', { className: 'link', textContent: 'Editar' });
    edit.addEventListener('click', () => {
      form.elements.id.value = c.id;
      form.elements.nombre.value = c.nombre;
      form.elements.email.value = c.email;
      form.elements.pais.value = c.pais;
      $('#cliente-submit').textContent = `Guardar cliente ${c.id}`;
      $('#cliente-cancel').hidden = false;
      form.elements.nombre.focus();
    });
    const del = el('button', { className: 'link', textContent: 'Eliminar' });
    del.addEventListener('click', busy(del, async () => {
      if (!confirm(`¿Eliminar el cliente ${c.id} (${c.email})?`)) return;
      await call('clientes', 'DELETE', `/api/clientes/${c.id}`);
      await loadClientes();
    }));
    return el('tr', {},
      el('td', {}, c.id), el('td', {}, c.nombre), el('td', {}, c.email), el('td', {}, c.pais),
      el('td', { className: 'actions' }, edit, del));
  }));
}
$('#clientes-refresh').addEventListener('click', busy($('#clientes-refresh'), loadClientes));

form.addEventListener('submit', busy($('#cliente-submit'), async () => {
  const id = form.elements.id.value;
  const r = id
    ? await call('clientes', 'PUT', `/api/clientes/${id}`, { json: formData() })
    : await call('clientes', 'POST', '/api/clientes', { json: formData() });
  if (r.ok) { resetForm(); await loadClientes(); }
}));

$('#cliente-buscar').addEventListener('submit', busy($('#cliente-buscar button'), async () => {
  const id = encodeURIComponent($('#cliente-buscar').elements.id.value.trim());
  await call('clientes', 'GET', `/api/clientes/${id}`);
}));

/* ---------- Planes ---------- */
const money = (p) => new Intl.NumberFormat('es-DO', { style: 'currency', currency: p.moneda || 'DOP' }).format(p.precioMensual);
function renderPlanes(target, data) {
  const plans = Array.isArray(data) ? data : data && typeof data === 'object' && 'id' in data ? [data] : [];
  $(target).replaceChildren(...plans.map((p) => el('div', { className: 'plan' },
    el('div', { className: 'meta' }, `Plan #${p.id}`),
    el('strong', {}, p.nombre),
    el('div', { className: 'price' }, money(p)),
    el('div', { className: 'meta' }, 'por mes'))));
}
$('#planes-all').addEventListener('click', busy($('#planes-all'), async () => {
  const r = await call('planes', 'GET', '/api/planes');
  renderPlanes('#planes-out', r.ok ? r.data : []);
}));
$('#planes-one').addEventListener('submit', busy($('#planes-one button'), async () => {
  const id = encodeURIComponent($('#planes-one').elements.id.value.trim());
  const r = await call('planes', 'GET', `/api/planes/${id}`);
  renderPlanes('#planes-out', r.ok ? r.data : []);
}));

/* ---------- Integraciones ---------- */
$('#int-planes').addEventListener('click', busy($('#int-planes'), async () => {
  const r = await call('clientes', 'GET', '/api/integraciones/planes');
  renderPlanes('#int-planes-out', r.ok ? r.data : []);
}));
$('#int-producto').addEventListener('submit', busy($('#int-producto button'), async () => {
  const id = encodeURIComponent($('#int-producto').elements.id.value.trim());
  await call('clientes', 'GET', `/api/integraciones/productos/${id}`);
}));

/* ---------- SOAP ---------- */
const envelope = (id) => `<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
  <soap:Body>
    <GetProduct xmlns="urn:claro:productos">
      <id>${id}</id>
    </GetProduct>
  </soap:Body>
</soap:Envelope>`;
const ENVELOPE_NO_NS = `<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
  <soap:Body>
    <GetProduct>
      <id>1</id>
    </GetProduct>
  </soap:Body>
</soap:Envelope>`;
const soapTemplate = $('#soap-template');
const applyTemplate = () => {
  $('#soap-body').value = soapTemplate.value === 'nons' ? ENVELOPE_NO_NS : envelope(soapTemplate.value);
};
soapTemplate.addEventListener('change', applyTemplate);
applyTemplate();
$('#soap-send').addEventListener('click', busy($('#soap-send'), () =>
  call('productos', 'POST', '/soap/productos', { xml: $('#soap-body').value, headers: { SOAPAction: $('#soap-action').value } })));
$('#soap-wsdl').addEventListener('click', busy($('#soap-wsdl'), () => call('productos', 'GET', '/soap/productos?wsdl')));

/* ---------- Escenarios ---------- */
const VALID = 'Nombre, correo válido y código de país ISO de dos letras son obligatorios';
const run = { email: '', id: null };
const soapCall = (xml) => ({ xml, headers: { SOAPAction: '"urn:claro:productos/GetProduct"' } });
const scenarios = [
  { name: 'Crear cliente válido', svc: 'clientes', method: 'POST', path: '/api/clientes', expect: 201,
    opts: () => ({ json: { nombre: ' Ana Pérez ', email: run.email.toUpperCase(), pais: 'do' } }),
    check: (r) => r.data?.pais === 'DO' && r.data?.email === run.email, after: (r) => { run.id = r.data?.id; } },
  { name: 'Obtener cliente creado', svc: 'clientes', method: 'GET', path: () => `/api/clientes/${run.id}`, expect: 200 },
  { name: 'Correo duplicado', svc: 'clientes', method: 'POST', path: '/api/clientes', expect: 409,
    opts: () => ({ json: { nombre: 'Otra', email: run.email, pais: 'DO' } }) },
  { name: 'Actualizar cliente', svc: 'clientes', method: 'PUT', path: () => `/api/clientes/${run.id}`, expect: 200,
    opts: () => ({ json: { nombre: 'Ana P. Pérez', email: run.email, pais: 'US' } }), check: (r) => r.data?.pais === 'US' },
  { name: 'Eliminar cliente', svc: 'clientes', method: 'DELETE', path: () => `/api/clientes/${run.id}`, expect: 204 },
  { name: 'Obtener eliminado', svc: 'clientes', method: 'GET', path: () => `/api/clientes/${run.id}`, expect: 404 },
  { name: 'Nombre vacío', svc: 'clientes', method: 'POST', path: '/api/clientes', expect: 400,
    opts: () => ({ json: { nombre: '', email: 'x@example.com', pais: 'DO' } }), check: (r) => r.data?.error === VALID },
  { name: 'Correo inválido', svc: 'clientes', method: 'POST', path: '/api/clientes', expect: 400,
    opts: () => ({ json: { nombre: 'Ana', email: 'ana.example.com', pais: 'DO' } }) },
  { name: 'País de 3 letras', svc: 'clientes', method: 'POST', path: '/api/clientes', expect: 400,
    opts: () => ({ json: { nombre: 'Ana', email: 'ana@example.com', pais: 'DOM' } }) },
  { name: 'JSON mal formado', svc: 'clientes', method: 'POST', path: '/api/clientes', expect: 400,
    opts: () => ({ json: '{"nombre":"Ana",' }) },
  { name: 'Cliente inexistente', svc: 'clientes', method: 'GET', path: '/api/clientes/999999', expect: 404 },
  { name: 'Planes vía clientes', svc: 'clientes', method: 'GET', path: '/api/integraciones/planes', expect: 200,
    check: (r) => Array.isArray(r.data) && r.data.length > 0 },
  { name: 'Producto 1 vía clientes', svc: 'clientes', method: 'GET', path: '/api/integraciones/productos/1', expect: 200,
    check: (r) => r.data?.nombre === 'Internet hogar' },
  { name: 'Producto inexistente vía clientes', svc: 'clientes', method: 'GET', path: '/api/integraciones/productos/99', expect: 502 },
  { name: 'Producto id 0 vía clientes', svc: 'clientes', method: 'GET', path: '/api/integraciones/productos/0', expect: 400 },
  { name: 'Listar planes', svc: 'planes', method: 'GET', path: '/api/planes', expect: 200, check: (r) => r.data?.length === 2 },
  { name: 'Plan inexistente', svc: 'planes', method: 'GET', path: '/api/planes/99', expect: 404 },
  { name: 'SOAP GetProduct 2', svc: 'productos', method: 'POST', path: '/soap/productos', expect: 200,
    opts: () => soapCall(envelope(2)), check: (r) => r.text.includes('<nombre>Telefonía móvil</nombre>') },
  { name: 'SOAP producto inexistente', svc: 'productos', method: 'POST', path: '/soap/productos', expect: 500,
    opts: () => soapCall(envelope(99)), check: (r) => r.text.includes('Producto no encontrado') },
  { name: 'SOAP id no numérico', svc: 'productos', method: 'POST', path: '/soap/productos', expect: 500,
    opts: () => soapCall(envelope('abc')), check: (r) => r.text.includes('Solicitud SOAP inválida') },
];
const resolve = (v) => (typeof v === 'function' ? v() : v);

const rows = scenarios.map((s) => {
  const got = el('td', {}, '—');
  const btn = el('button', { className: 'ghost small', textContent: 'Ejecutar' });
  const row = el('tr', {},
    el('td', {}, s.name),
    el('td', { className: 'req' }, `${s.method} ${typeof s.path === 'string' ? s.path : '/api/clientes/{id}'}`),
    el('td', {}, el('span', { className: statusClass(s.expect) }, s.expect)),
    got,
    el('td', { className: 'actions' }, btn));
  s.exec = async () => {
    if (!run.email) run.email = `qa.${Date.now()}@example.com`;
    const r = await call(s.svc, s.method, resolve(s.path), s.opts ? s.opts() : {});
    s.after?.(r);
    const pass = r.status === s.expect && (!s.check || s.check(r));
    got.replaceChildren(el('span', { className: statusClass(r.status) }, statusText(r.status)), ' ',
      el('span', { className: pass ? 'pass' : 'fail' }, pass ? '✓' : '✗'));
    return pass;
  };
  btn.addEventListener('click', busy(btn, s.exec));
  return row;
});
$('#scenarios-body').replaceChildren(...rows);

$('#run-all').addEventListener('click', busy($('#run-all'), async () => {
  run.email = `qa.${Date.now()}@example.com`;
  run.id = null;
  let passed = 0;
  for (const s of scenarios) if (await s.exec()) passed++;
  const summary = $('#scenario-summary');
  summary.hidden = false;
  summary.className = `summary ${passed === scenarios.length ? 'pass' : 'fail'}`;
  summary.textContent = `${passed} de ${scenarios.length} escenarios cumplen el resultado esperado.`;
}));

checkHealth();
