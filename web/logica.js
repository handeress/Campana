/* Campaña · reglas compartidas por la app y el panel. Sin datos.
   items: {id:{tipo:'producto'|'bloque'|'post', t, del?…}}
   producto: nombre, claves, orden · bloque: prod (id o '*' = todos), nombre, texto, imgs[], op (opcional), claves, orden, borrador
   post: nombre, prod, claves, fecha, link, gasto, alcance, clics */
(function (g) {
  'use strict';
  const norm = s => String(s || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().replace(/[^a-z0-9ñ$]+/g, ' ').trim();
  const lista = (I, tipo) => Object.entries(I || {}).filter(([, x]) => x.tipo === tipo && !x.del).map(([id, x]) => ({ id, ...x })).sort((a, b) => (a.orden || 0) - (b.orden || 0) || (a.nombre || '').localeCompare(b.nombre || ''));
  const claves = x => String(x.claves || '').split(/[,\n]/).map(norm).filter(Boolean);
  const tiene = (txt, k) => (' ' + txt + ' ').includes(' ' + k + ' ') || (k.length > 3 && (' ' + txt + ' ').includes(' ' + k + 's ')) || (k.length > 3 && (' ' + txt + ' ').includes(' ' + k + 'es '));
  const GENERAL = ['informacion', 'info', 'detalles', 'detalle', 'mas informacion', 'saber mas', 'este producto'];
  const bloques = (I, prod) => lista(I, 'bloque').filter(b => b.prod === prod || b.prod === '*');
  const sirve = b => !b.borrador && ((b.texto || '').trim() || (b.imgs || []).length);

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
  function arma(I, ids, libre) {
    const B = lista(I, 'bloque').filter(b => ids.includes(b.id)).sort((a, b) => (a.prod === '*') - (b.prod === '*') || (!!a.op) - (!!b.op) || (a.orden || 0) - (b.orden || 0));
    return { texto: [String(libre || '').trim(), ...B.map(b => (b.texto || '').trim())].filter(Boolean).join('\n\n'), imgs: [...new Set(B.flatMap(b => b.imgs || []))], nombres: B.map(b => b.nombre) };
  }
  /* Resultado por post: contactos, cuántos respondieron después del envío y lo que costó cada uno. */
  function resultados(I, C) {
    const L = Object.values(C || {}).filter(c => !c.del), f = l => ({ contactos: l.length, enviados: l.filter(c => (c.envios || []).length).length, respondieron: l.filter(c => (c.respuestas || []).length).length, interesados: l.filter(c => ['interesado', 'cotizado', 'vendido'].includes(c.estado)).length, vendidos: l.filter(c => c.estado === 'vendido').length });
    const S = lista(I, 'post').map(s => { const r = f(L.filter(c => c.post === s.id)); return { id: s.id, nombre: s.nombre, gasto: +s.gasto || 0, ...r, porContacto: s.gasto && r.contactos ? Math.round(s.gasto / r.contactos) : 0, porInteresado: s.gasto && r.interesados ? Math.round(s.gasto / r.interesados) : 0 }; });
    const sin = L.filter(c => !c.post || !I[c.post] || I[c.post].del); if (sin.length) S.push({ id: '', nombre: 'Sin post', gasto: 0, ...f(sin), porContacto: 0, porInteresado: 0 }); return S;
  }
  const une = (a, b) => { const r = { ...a }; for (const k in b) if (!r[k] || (b[k].t || 0) > (r[k].t || 0)) r[k] = b[k]; return r; };
  const E = s => String(s == null ? '' : s).replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
  g.Logica = { norm, lista, bloques, sirve, claves, analiza, marca, arma, resultados, une, E };
})(typeof window === 'undefined' ? globalThis : window);
