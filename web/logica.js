/* Campaña · reglas compartidas por la app y el panel. Sin datos.
   items: {id:{tipo:'producto'|'bloque'|'post'|'camp'|'cfg', t, del?…}}
   producto: nombre, claves, orden · bloque: prod (id o '*' = todos), nombre, texto, imgs[], docs[{n,nombre}], links[{t,u}], off[] (lo que está pero no se envía), op (opcional), claves, orden, borrador
   post: nombre, prod, camp, claves, fecha, gasto · camp: nombre, desde, hasta · cfg: dias (para recordar el seguimiento)
   contacto: id, contacto, numero, nombre, lugar, valor, prod, post, camp, estado, nota, seguir (fecha), seguirQue, seguirAuto, mensaje, iniciales[], respuestas[], envios[{fecha,hora,contenido[],imagenes,docs[],links[],texto,mensaje,estado}] */
(function (g) {
  'use strict';
  const norm = s => String(s || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().replace(/[^a-z0-9ñ$]+/g, ' ').trim();
  const lista = (I, tipo) => Object.entries(I || {}).filter(([, x]) => x.tipo === tipo && !x.del).map(([id, x]) => ({ id, ...x })).sort((a, b) => (a.orden || 0) - (b.orden || 0) || (a.nombre || '').localeCompare(b.nombre || ''));
  const claves = x => String(x.claves || '').split(/[,\n]/).map(norm).filter(Boolean);
  const tiene = (txt, k) => (' ' + txt + ' ').includes(' ' + k + ' ') || (k.length > 3 && (' ' + txt + ' ').includes(' ' + k + 's ')) || (k.length > 3 && (' ' + txt + ' ').includes(' ' + k + 'es '));
  const GENERAL = ['informacion', 'info', 'detalles', 'detalle', 'mas informacion', 'saber mas', 'este producto'];
  const bloques = (I, prod) => lista(I, 'bloque').filter(b => b.prod === prod || b.prod === '*');
  const va = (b, k) => !(b.off || []).includes(k);
  const sirve = b => !b.borrador && !!((b.texto || '').trim() || (b.imgs || []).length || (b.docs || []).length || (b.links || []).length);

  /* Qué producto y post es, y qué marcar. pregunta: lo último que escribió y no se le ha respondido. */
  function analiza(I, chat) {
    const M = chat.mensajes || [], suyos = M.filter(m => !m.mio), u = M.map(m => m.mio).lastIndexOf(true), nuevos = M.slice(u + 1).filter(m => !m.mio), reg = chat.registro, P = lista(I, 'producto'), S = lista(I, 'post');
    const todo = norm(suyos.map(m => m.texto + ' ' + (m.extra || '')).join(' ')), preg = norm(nuevos.map(m => m.texto).join(' '));
    const enc = L => L.map(x => ({ x, n: Math.max(0, ...claves(x).concat(norm(x.nombre)).filter(k => k && tiene(todo, k)).map(k => k.length)) })).filter(y => y.n).sort((a, b) => b.n - a.n);
    const ps = enc(S), pp = enc(P); let post = (reg && reg.post) || (ps[0] && (!ps[1] || ps[0].n > ps[1].n) ? ps[0].x.id : ''), prod = (reg && reg.prod) || '';
    if (!prod && post) prod = (S.find(s => s.id === post) || {}).prod || '';
    if (!prod && pp[0] && (!pp[1] || pp[0].n > pp[1].n)) prod = pp[0].x.id;
    const seguro = !!prod; if (!prod && P.length === 1) prod = P[0].id;
    if (!P.some(p => p.id === prod)) prod = '';
    if (!post && prod) { const l = S.filter(s => s.prod === prod); if (l.length === 1) post = l[0].id; }
    return { prod, post, seguro, pregunta: nuevos.map(m => m.texto).join('\n'), preg, ...marca(I, prod, preg, !!(reg && (reg.envios || []).length)) };
  }
  /* Pregunta puntual → solo eso. Pide información en general, o es la primera vez y no preguntó nada puntual → la ficha general. */
  function marca(I, prod, preg, yaEnviado) {
    const B = bloques(I, prod).filter(sirve), p = B.filter(b => claves(b).some(k => tiene(preg, k))), gen = GENERAL.some(k => tiene(preg, k)), usaGen = gen || (!p.length && !yaEnviado);
    return { marcados: B.filter(b => p.includes(b) || (usaGen && !b.op && b.prod !== '*')).map(b => b.id), puntual: p.map(b => b.id), general: usaGen };
  }
  /* cam: cambios solo para este mensaje, {id:{texto,off}}. */
  function arma(I, ids, libre, cam) {
    const B = lista(I, 'bloque').filter(b => ids.includes(b.id)).sort((a, b) => (a.prod === '*') - (b.prod === '*') || (!!a.op) - (!!b.op) || (a.orden || 0) - (b.orden || 0)).map(b => ({ ...b, ...((cam || {})[b.id] || {}) })), docs = [], links = [];
    const T = B.map(b => { const l = (b.links || []).filter(x => x.u && va(b, x.u)); links.push(...l); for (const d of b.docs || []) if (va(b, d.n) && !docs.some(x => x.n === d.n)) docs.push(d); return [(b.texto || '').trim(), l.map(x => (x.t ? x.t.trim() + ': ' : '') + x.u.trim()).join('\n')].filter(Boolean).join('\n\n'); });
    return { texto: [String(libre || '').trim(), ...T].filter(Boolean).join('\n\n'), imgs: [...new Set(B.flatMap(b => (b.imgs || []).filter(n => va(b, n))))], docs, links, nombres: B.map(b => b.nombre) };
  }
  /* Campaña de un contacto: la que se le puso, la de su post o la única que estaba corriendo ese día. */
  const vivas = (I, f) => lista(I, 'camp').filter(k => (k.desde || k.hasta) && (!k.desde || f >= k.desde) && (!k.hasta || f <= k.hasta));
  function campDe(I, c, fecha) { const ok = id => id && I[id] && !I[id].del ? id : ''; const k = ok(c.camp) || ok(((I || {})[c.post] || {}).camp); if (k) return k; const v = vivas(I, fecha || c.fecha || ''); return v.length === 1 ? v[0].id : ''; }
  /* Resultado por post y por campaña: contactos, cuántos respondieron después del envío y lo que costó cada uno. */
  const cuenta = l => ({ contactos: l.length, enviados: l.filter(c => (c.envios || []).length).length, respondieron: l.filter(c => (c.respuestas || []).length).length, interesados: l.filter(c => ['interesado', 'cotizado', 'vendido'].includes(c.estado)).length, vendidos: l.filter(c => c.estado === 'vendido').length });
  const cuesta = (r, g) => ({ ...r, gasto: g, porContacto: g && r.contactos ? Math.round(g / r.contactos) : 0, porInteresado: g && r.interesados ? Math.round(g / r.interesados) : 0 });
  function resultados(I, C) {
    const L = Object.values(C || {}).filter(c => !c.del), S = lista(I, 'post').map(s => ({ id: s.id, nombre: s.nombre, ...cuesta(cuenta(L.filter(c => c.post === s.id)), +s.gasto || 0) }));
    const sin = L.filter(c => !c.post || !I[c.post] || I[c.post].del); if (sin.length) S.push({ id: '', nombre: 'Sin post', ...cuesta(cuenta(sin), 0) }); return S;
  }
  const deCamp = (I, C, id) => cuesta(cuenta(Object.values(C || {}).filter(c => !c.del && campDe(I, c) === id)), lista(I, 'post').filter(s => s.camp === id).reduce((a, s) => a + (+s.gasto || 0), 0));

  /* ---------- Todo lo enviado ---------- */
  const num = s => String(s || '').replace(/\D/g, '');
  const quien = c => c.nombre || c.contacto || '';
  function enviados(I, C) { return Object.values(C || {}).filter(c => !c.del).flatMap(c => (c.envios || []).map((e, i) => ({ c, e, i, k: c.id + '|' + i, camp: campDe(I, c, e.fecha), prod: e.prod || c.prod || '' }))).sort((a, b) => (b.e.fecha + b.e.hora).localeCompare(a.e.fecha + a.e.hora)); }
  /* f: q (número o nombre), que ('@img','@pdf','@link', 'b:nombre del contenido', 'd:nombre del PDF'), camp, prod, desde, hasta */
  function filtra(l, f) {
    const q = norm(f.q), n = num(f.q);
    return l.filter(({ c, e, camp, prod }) => (!q || (n.length > 2 && num(c.numero || c.contacto).includes(n)) || (/[a-zñ]/.test(q) && norm([c.nombre, c.contacto, c.lugar].join(' ')).includes(q))) && (!f.camp || (f.camp === '-' ? !camp : camp === f.camp)) && (!f.prod || prod === f.prod) && (!f.desde || e.fecha >= f.desde) && (!f.hasta || e.fecha <= f.hasta) &&
      (!f.que || (f.que === '@img' ? e.imagenes > 0 : f.que === '@pdf' ? (e.docs || []).length > 0 : f.que === '@link' ? (e.links || []).length > 0 : f.que.startsWith('d:') ? (e.docs || []).includes(f.que.slice(2)) : (e.contenido || []).includes(f.que.slice(2)))));
  }
  const queSeEnvio = l => ({ contenidos: [...new Set(l.flatMap(x => x.e.contenido || []))].sort(), docs: [...new Set(l.flatMap(x => x.e.docs || []))].sort() });

  /* ---------- Seguimiento ---------- */
  const dias = (a, b) => Math.round((Date.parse(b + 'T12:00') - Date.parse(a + 'T12:00')) / 864e5);
  const suma = (f, n) => { const d = new Date(f + 'T12:00'); d.setDate(d.getDate() + n); return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0'); };
  const cerrado = c => c.estado === 'vendido' || c.estado === 'no interesado';
  const toca = (c, hoy) => !c.del && !cerrado(c) && !!c.seguir && c.seguir <= hoy;
  function historia(c) { const H = [], p = (c.iniciales || []).length ? c.iniciales : c.mensaje ? [{ fecha: c.fecha, hora: c.hora, texto: c.mensaje }] : [];
    for (const m of p) H.push({ q: 'el', f: m.fecha || c.fecha || '', h: m.hora || c.hora || '', texto: m.texto }); (c.envios || []).forEach((e, i) => H.push({ q: 'yo', f: e.fecha, h: e.hora, e, i })); for (const m of c.respuestas || []) H.push({ q: 'el', f: m.fecha || '', h: m.hora || '', texto: m.texto });
    return H.map((x, i) => ({ x, i })).sort((a, b) => (a.x.f + a.x.h).localeCompare(b.x.f + b.x.h) || a.i - b.i).map(y => y.x); }
  const cuando = (f, hoy) => { const d = dias(f, hoy); return d === 0 ? 'hoy' : d === 1 ? 'ayer' : d === -1 ? 'mañana' : d > 1 ? `hace ${d} días` : `en ${-d} días`; };
  /* Cómo va, en una línea: para la lista. */
  function va1(c, hoy) { const H = historia(c), u = H[H.length - 1]; if (!u || !u.f) return ''; return u.q === 'yo' ? (u.f === hoy ? 'Le enviaste hoy' : `Sin respuesta ${cuando(u.f, hoy).replace('hace', 'desde hace')}`) : ((c.envios || []).length ? 'Respondió ' : 'Escribió ') + cuando(u.f, hoy); }
  /* Resumen del cliente, frase por frase. Solo lo que consta: nada supuesto. */
  function resumen(I, c, hoy) {
    const y = l => l.length < 2 ? l.join('') : l.slice(0, -1).join(', ') + ' y ' + l[l.length - 1], fe = f => (f || '').split('-').reverse().slice(0, 2).join('/'), pr = ((I || {})[c.prod] || {}).nombre || c.producto || '', po = ((I || {})[c.post] || {}).nombre || c.postNombre || '', E = c.envios || [], R = c.respuestas || [], O = [];
    O.push(`${quien(c)} escribió el ${fe(c.fecha)}${pr ? ` por ${pr}` : ''}${po ? `, desde el post ${po}` : ''}.`);
    if (c.lugar) O.push(`Lugar: ${c.lugar}.`);
    const ya = [...new Set(E.flatMap(e => e.contenido || []))], im = E.reduce((a, e) => a + (e.imagenes || 0), 0), dc = [...new Set(E.flatMap(e => e.docs || []))];
    O.push(E.length ? `Le enviaste ${y(ya) || 'un mensaje'}${im ? `, con ${im} ${im === 1 ? 'imagen' : 'imágenes'}` : ''}${dc.length ? `, y ${dc.length === 1 ? 'el PDF' : 'los PDF'} ${y(dc)}` : ''}. Último envío, ${cuando(E[E.length - 1].fecha, hoy)}.` : 'Todavía no le has enviado nada.');
    O.push(R.length ? `Respondió ${R.length === 1 ? 'una vez' : R.length + ' veces'}. Lo último${R[R.length - 1].fecha ? ', ' + cuando(R[R.length - 1].fecha, hoy) : ''}: «${String(R[R.length - 1].texto).replace(/\s+/g, ' ').slice(0, 140)}».` : E.length ? 'No ha respondido.' : '');
    const f = c.prod ? bloques(I, c.prod).filter(b => sirve(b) && b.prod !== '*' && !ya.includes(b.nombre)).map(b => b.nombre) : []; if (E.length && f.length && !cerrado(c)) O.push(`Falta por enviarle: ${y(f)}.`);
    if (c.valor) O.push(`Valor cotizado: $${(+c.valor).toLocaleString('es-CO')}.`); O.push(`Estado: ${c.estado || 'nuevo'}.`); if (c.seguir && !cerrado(c)) O.push(`Próximo paso${c.seguirQue ? ': ' + c.seguirQue : c.seguirAuto ? ': escribirle si no responde' : ''}, ${cuando(c.seguir, hoy)}.`); if (c.nota) O.push(`Nota: ${c.nota}`); return O.filter(Boolean);
  }
  /* Chat exportado de WhatsApp. El nombre del archivo dice con quién es; lo que no lo escribió esa persona, lo escribió Andrés. */
  const digitos = s => { const d = String(s || '').replace(/[\u200e\u200f\u202a-\u202e\u2066-\u2069]/g, '').trim(); return /^\+?[\d\s\u00a0().-]+$/.test(d) && d.replace(/\D/g, '').length >= 8 ? d.replace(/\D/g, '') : ''; };
  const idDe = c => digitos(c) ? 't:' + digitos(c) : 'n:' + norm(c);
  function leeChat(c) {
    const lim = s => String(s || '').replace(/[\u200e\u200f\u202a-\u202e\u2066-\u2069]/g, ''), M = []; let quien = '';
    for (const n of [c.nombre, c.interno, c.asunto]) { const m = /(?:chat\s+(?:de\s+whatsapp\s+)?(?:con|with)|whatsapp\s+chat\s+with|chat\s+de\s+whatsapp\s+con)\s+(.+?)(?:\s*\(\d+\))?(?:\.txt|\.zip)?$/i.exec(lim(n).trim()); if (m) { quien = m[1].trim(); break; } }
    const re = /^\[?(\d{1,2})[\/.-](\d{1,2})[\/.-](\d{2,4}),?\s+(\d{1,2}):(\d{2})(?::\d{2})?[\s\u00a0\u202f]*([ap])?\.?[\s\u00a0\u202f]*m?\.?\]?\s*(?:-\s*)?(.*)$/i;
    for (const l of lim(c.texto).split(/\r?\n/)) { const m = re.exec(l);
      if (!m) { if (M.length) M[M.length - 1].texto += '\n' + l; continue; }
      const k = m[7].indexOf(': '); if (k < 1 || (m[7].slice(0, k) !== quien && (k > 45 || /cifrad|encrypt|meta para|from meta|temporales|c[oó]digo de seguridad|security code|m[aá]s informaci[oó]n|learn more/i.test(m[7].slice(0, k))))) { M.push({ quien: '', texto: '' }); continue; }   // aviso de WhatsApp, no es un mensaje
      let h = +m[4]; if (m[6]) h = h % 12 + (m[6].toLowerCase() === 'p' ? 12 : 0);
      M.push({ quien: m[7].slice(0, k), texto: m[7].slice(k + 2), fecha: (m[3].length === 2 ? '20' + m[3] : m[3]) + '-' + m[2].padStart(2, '0') + '-' + m[1].padStart(2, '0'), hora: String(h).padStart(2, '0') + ':' + m[5] }); }
    const V = M.filter(m => m.quien && m.texto.trim()); if (!quien && V[0]) quien = V[0].quien; if (!quien || !V.length) return null;
    const igual = a => digitos(quien) ? digitos(a) === digitos(quien) : norm(a) === norm(quien);
    return { contacto: quien, numero: digitos(quien), id: idDe(quien), mensajes: V.map(m => ({ mio: !igual(m.quien), texto: m.texto.trim(), fecha: m.fecha, hora: m.hora })) };
  }
  /* Ficha del contacto a partir del chat: se rehace completa cada vez que se exporta, y conserva lo que Andrés puso. */
  function registra(c, antes, ahora) {
    const M = c.mensajes, i = M.findIndex(m => m.mio), s = (i < 0 ? M : M.slice(0, i)).filter(m => !m.mio), p = M.find(m => !m.mio) || {}, r = { ...(antes || {}), id: c.id, contacto: c.contacto, numero: c.numero };
    r.fecha = p.fecha || ahora.slice(0, 10); r.hora = p.hora || ahora.slice(11, 16); r.mensaje = s.map(m => m.texto).join('\n'); r.respuestas = i < 0 ? [] : M.slice(i).filter(m => !m.mio).map(({ fecha, hora, texto }) => ({ fecha, hora, texto })); r.estado = r.estado || 'nuevo'; return r;
  }
  const une = (a, b) => { const r = { ...a }; for (const k in b) if (!r[k] || (b[k].t || 0) > (r[k].t || 0)) r[k] = b[k]; return r; };
  const E = s => String(s == null ? '' : s).replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
  g.Logica = { norm, lista, bloques, sirve, va, claves, analiza, marca, arma, resultados, deCamp, campDe, vivas, enviados, filtra, queSeEnvio, quien, dias, suma, cerrado, toca, historia, cuando, va1, resumen, une, E, leeChat, registra, idDe };
})(typeof window === 'undefined' ? globalThis : window);
