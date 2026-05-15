/**
 * ws-client.js
 * Conecta al WebSocket STOMP del servidor.
 * Cuando llega un nuevo evento de seguridad, actualiza
 * la tabla del dashboard sin recargar la página.
 */
(function () {
  const dot = document.getElementById('ws-dot');
  let eventCount = 0;

  const sock  = new SockJS('/ws');
  const stomp = Stomp.over(sock);

  stomp.debug = null; // silenciar logs de STOMP en consola

  stomp.connect({}, function () {
    if (dot) dot.classList.add('active');

    // Suscribirse al topic de eventos
    stomp.subscribe('/topic/events', function (msg) {
      const ev = JSON.parse(msg.body);
      eventCount++;
      agregarFilaEvento(ev);
      actualizarContadores(ev);
    });

  }, function (err) {
    // Error de conexión — indicador apagado
    if (dot) dot.classList.remove('active');
    console.warn('WebSocket desconectado:', err);
    // Reintentar en 5 segundos
    setTimeout(() => location.reload(), 5000);
  });

  function agregarFilaEvento(ev) {
    const tbody = document.getElementById('events-tbody');
    if (!tbody) return;

    // Eliminar fila de "esperando" si existe
    const empty = tbody.querySelector('.empty-msg');
    if (empty) empty.closest('tr').remove();

    // Clase del pill según tipo
    const pillClass = {
      'ESCANEO_PUERTOS': 'pill-scan',
      'BRUTE_FORCE_SSH': 'pill-brute',
      'KNOCK_VALIDO':    'pill-knock',
      'BLOCK_MANUAL':    'pill-block',
      'SURICATA_ALERTA': 'pill-block',
    }[ev.tipo] || 'pill-block';

    const hora = ev.timestamp
      ? new Date(ev.timestamp).toLocaleTimeString('es-MX', {hour12: false})
      : new Date().toLocaleTimeString('es-MX', {hour12: false});

    const tr = document.createElement('tr');
    tr.innerHTML = `
      <td class="mono">${hora}</td>
      <td><span class="pill ${pillClass}">${ev.tipo}</span></td>
      <td class="mono">${ev.ipOrigen || '—'}</td>
      <td>${ev.accion || '—'}</td>
    `;

    // Insertar al inicio (más reciente primero)
    tbody.insertBefore(tr, tbody.firstChild);

    // Mantener máximo 50 filas
    while (tbody.children.length > 50) tbody.removeChild(tbody.lastChild);

    // Actualizar contador
    const cnt = document.getElementById('ev-count');
    if (cnt) cnt.textContent = eventCount;
  }

  function actualizarContadores(ev) {
    // Actualizar "último evento"
    const last = document.getElementById('stat-last');
    if (last) last.textContent = ev.tipo ? ev.tipo.replace('_', ' ') : '—';

    // Incrementar contador de ataques si aplica
    if (['ESCANEO_PUERTOS', 'BRUTE_FORCE_SSH', 'SURICATA_ALERTA'].includes(ev.tipo)) {
      const el = document.getElementById('stat-ataques');
      if (el) el.textContent = parseInt(el.textContent || '0') + 1;
    }

    if (ev.accion === 'BLOQUEADO') {
      const el = document.getElementById('stat-blocked');
      if (el) el.textContent = parseInt(el.textContent || '0') + 1;
    }
  }
})();
