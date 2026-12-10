const fmtCOP = (val) => new Intl.NumberFormat('es-CO', {
    style: 'currency',
    currency: 'COP',
    maximumFractionDigits: 0
}).format(Number(val || 0));

let cacheCargos = [];
let cacheEmpleados = [];

function setButtonBusy(button, busy, busyText = 'Procesando...') {
    if (!button) return;
    if (busy) {
        button.dataset.originalText = button.textContent;
        button.textContent = busyText;
        button.disabled = true;
        button.setAttribute('aria-busy', 'true');
    } else {
        button.textContent = button.dataset.originalText || button.textContent;
        delete button.dataset.originalText;
        button.disabled = false;
        button.removeAttribute('aria-busy');
    }
}

function toast(msg, isError = false) {
    const container = document.getElementById('toast-container');
    const div = document.createElement('div');
    div.className = `toast ${isError ? 'toast-err' : 'toast-ok'}`;
    div.style.setProperty('--toast-duration', '6500ms');

    const icon = document.createElement('span');
    icon.className = 'toast-icon';
    icon.setAttribute('aria-hidden', 'true');
    icon.textContent = isError ? '×' : '✓';

    const content = document.createElement('div');
    content.className = 'toast-content';

    const title = document.createElement('strong');
    title.className = 'toast-title';
    title.textContent = isError ? 'No se pudo completar' : '¡Listo!';

    const message = document.createElement('span');
    message.className = 'toast-message';
    message.textContent = msg;
    content.append(title, message);

    const close = document.createElement('button');
    close.type = 'button';
    close.className = 'toast-close';
    close.setAttribute('aria-label', 'Cerrar notificación');
    close.textContent = '×';

    div.setAttribute('role', isError ? 'alert' : 'status');
    div.setAttribute('aria-live', isError ? 'assertive' : 'polite');
    div.append(icon, content, close);
    container.appendChild(div);

    const dismiss = () => {
        div.classList.add('toast-hiding');
        setTimeout(() => div.remove(), 180);
    };
    const timeout = setTimeout(dismiss, 6500);
    close.addEventListener('click', () => {
        clearTimeout(timeout);
        dismiss();
    });
}

async function api(url, options = {}) {
    const res = await fetch(url, {
        headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
        ...options
    });
    const text = await res.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch { data = text; }
    if (!res.ok) {
        const msg = (data && (data.mensaje || data.message)) ? (data.mensaje || data.message) : `Error HTTP ${res.status}`;
        throw new Error(msg);
    }
    return data;
}

function badgeEstado(estado) {
    const e = String(estado || '').toLowerCase();
    if (['aprobado', 'firmado', 'pagado', 'true', 'activo', 'activa'].includes(e)) return `<span class="badge badge-green">${estado}</span>`;
    if (['pendiente', 'solicitado'].includes(e)) return `<span class="badge badge-yellow">${estado}</span>`;
    if (['en_pago'].includes(e)) return `<span class="badge badge-blue">${estado}</span>`;
    if (['vencido', 'rechazado', 'false', 'inactivo', 'inactiva'].includes(e)) return `<span class="badge badge-red">${estado}</span>`;
    return `<span class="badge badge-gray">${estado}</span>`;
}

// Navegacion por pestanas
document.querySelectorAll('.tab-btn').forEach(btn => {
    btn.addEventListener('click', () => {
        document.querySelectorAll('.tab-btn').forEach(b => b.classList.remove('active'));
        document.querySelectorAll('.tab-panel').forEach(p => p.classList.remove('active'));
        btn.classList.add('active');
        document.getElementById('tab-' + btn.dataset.tab).classList.add('active');
        if (btn.dataset.tab === 'resumen') cargarResumen();
        if (btn.dataset.tab === 'empleados') { cargarCargos(); cargarEmpleados(); }
        if (btn.dataset.tab === 'fondo') { cargarEmpleados(); cargarAfiliaciones(); }
        if (btn.dataset.tab === 'prestamos') { cargarTiposPrestamo(); cargarEmpleados(); cargarPrestamos(); }
        if (btn.dataset.tab === 'firmas') { cargarFirmas(); cargarActualizaciones(); cargarWhatsappLog(); }
        if (btn.dataset.tab === 'nomina') { consultarNomina(); cargarReporteTipoEstado(); }
    });
});

// ======================== TAB 1: RESUMEN ========================
async function cargarResumen(showSuccess = false) {
    try {
        const [end, firmas, recaudo] = await Promise.all([
            api('/api/prestamos/reportes/endeudamiento-empleados'),
            api('/api/prestamos/reportes/prestamos-firmas'),
            api('/api/prestamos/reportes/recaudado-por-tipo')
        ]);

        const totalRecaudado = recaudo.reduce((acc, r) => acc + Number(r.total_recaudado || 0), 0);
        const pendientesFirma = firmas.filter(f => String(f.resumen_firmas).includes('PENDIENTE')).length;
        const aprobados = firmas.length - pendientesFirma;

        document.getElementById('kpi-grid').innerHTML = `
            <div class="kpi-card"><div class="kpi-label">Empleados Activos</div><div class="kpi-value">${end.length}</div></div>
            <div class="kpi-card"><div class="kpi-label">Préstamos con Doble Firma</div><div class="kpi-value">${aprobados}</div></div>
            <div class="kpi-card"><div class="kpi-label">Préstamos Pendientes de Firma</div><div class="kpi-value">${pendientesFirma}</div></div>
            <div class="kpi-card"><div class="kpi-label">Recaudado en Préstamos</div><div class="kpi-value">${fmtCOP(totalRecaudado)}</div></div>
        `;

        document.getElementById('tbl-endeudamiento').innerHTML = end.map(r => `
            <tr>
                <td>${r.documento}</td>
                <td>${r.empleado}</td>
                <td>${fmtCOP(r.salario)}</td>
                <td>${fmtCOP(r.aporte_mensual)}</td>
                <td>${fmtCOP(r.total_cuotas)}</td>
                <td>${r.porcentaje_cuotas}%</td>
                <td><strong>${r.porcentaje_total_endeudamiento}%</strong></td>
            </tr>
        `).join('');

        document.getElementById('tbl-prestamos-firmas').innerHTML = firmas.map(f => `
            <tr>
                <td>#${f.id_prestamo}</td>
                <td>${f.empleado}</td>
                <td>${f.tipo_prestamo}</td>
                <td>${fmtCOP(f.cuota_mensual)}</td>
                <td>${badgeEstado(f.firma_empleado || 'pendiente')}</td>
                <td>${badgeEstado(f.firma_gerente || 'pendiente')}</td>
                <td>${f.resumen_firmas}</td>
            </tr>
        `).join('');

        document.getElementById('tbl-recaudo-tipo').innerHTML = recaudo.map(r => `
            <tr>
                <td>${r.tipo_prestamo}</td>
                <td>${r.prestamos_con_recaudo}</td>
                <td><strong>${fmtCOP(r.total_recaudado)}</strong></td>
            </tr>
        `).join('');
        if (showSuccess) toast('Datos del resumen actualizados correctamente.');
    } catch (e) {
        toast(e.message, true);
    }
}

// ======================== TAB 2: EMPLEADOS Y CARGOS ========================
async function cargarCargos() {
    try {
        cacheCargos = await api('/api/cargos');
        document.getElementById('tbl-cargos').innerHTML = cacheCargos.map(c => `
            <tr><td>${c.idCargo}</td><td>${c.nombre}</td><td>${fmtCOP(c.salario)}</td></tr>
        `).join('');
        const select = document.getElementById('emp-cargo-select');
        select.innerHTML = cacheCargos.map(c =>
            `<option value="${c.idCargo}" data-salario="${c.salario}">${c.nombre} (${fmtCOP(c.salario)})</option>`
        ).join('');
        if (cacheCargos.length > 0 && !document.getElementById('emp-salario-input').value) {
            document.getElementById('emp-salario-input').value = cacheCargos[0].salario;
        }
    } catch (e) { toast(e.message, true); }
}

document.getElementById('emp-cargo-select').addEventListener('change', (ev) => {
    const opt = ev.target.selectedOptions[0];
    if (opt) document.getElementById('emp-salario-input').value = opt.dataset.salario;
});

async function cargarEmpleados(showSuccess = false) {
    try {
        const termino = encodeURIComponent(document.getElementById('emp-buscar').value || '');
        const soloActivos = document.getElementById('emp-solo-activos').checked;
        cacheEmpleados = await api(`/api/empleados?termino=${termino}&soloActivos=${soloActivos}`);

        document.getElementById('tbl-empleados').innerHTML = cacheEmpleados.map(e => `
            <tr>
                <td>${e.idEmpleado}</td>
                <td>${e.documento}</td>
                <td>${e.nombres} ${e.apellidos}</td>
                <td>${e.celular}</td>
                <td>${e.cargoNombre}</td>
                <td>${fmtCOP(e.salario)}</td>
                <td>${e.activo ? badgeEstado('Activo') : badgeEstado('Inactivo')}</td>
                <td class="actions">
                    <button class="btn btn-sm btn-info" onclick="abrirModalActualizacionOtp(${e.idEmpleado})">Editar con OTP</button>
                    <button class="btn btn-sm btn-secondary" onclick="abrirModalCargo(${e.idEmpleado})">Cargo</button>
                    ${e.activo
                        ? `<button class="btn btn-sm btn-danger" onclick="cambiarEstadoEmpleado(${e.idEmpleado}, false)">Inactivar</button>`
                        : `<button class="btn btn-sm btn-primary" onclick="cambiarEstadoEmpleado(${e.idEmpleado}, true)">Activar</button>`
                    }
                </td>
            </tr>
        `).join('');

        const optsActivos = cacheEmpleados.filter(e => e.activo)
            .map(e => `<option value="${e.idEmpleado}">${e.documento} - ${e.nombres} ${e.apellidos}</option>`).join('');
        document.getElementById('afi-empleado-select').innerHTML = optsActivos;
        document.getElementById('pre-empleado-select').innerHTML = optsActivos;
        if (showSuccess) {
            toast(cacheEmpleados.length === 1
                ? 'Se encontró 1 empleado.'
                : `Se encontraron ${cacheEmpleados.length} empleados.`);
        }
    } catch (e) { toast(e.message, true); }
}

document.getElementById('form-empleado').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const f = ev.target;
    const submitButton = f.querySelector('button[type="submit"]');
    setButtonBusy(submitButton, true, 'Registrando...');
    const payload = {
        documento: f.documento.value,
        nombres: f.nombres.value,
        apellidos: f.apellidos.value,
        celular: f.celular.value,
        correo: f.correo.value || null,
        direccion: f.direccion.value || null,
        fechaNacimiento: f.fechaNacimiento.value,
        cargoId: Number(f.cargoId.value),
        salario: Number(f.salario.value)
    };
    try {
        await api('/api/empleados', { method: 'POST', body: JSON.stringify(payload) });
        toast('Empleado registrado exitosamente.');
        f.reset();
        await cargarEmpleados();
    } catch (e) { toast(e.message, true); }
    finally { setButtonBusy(submitButton, false); }
});

document.getElementById('form-cargo').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const f = ev.target;
    const submitButton = f.querySelector('button[type="submit"]');
    setButtonBusy(submitButton, true, 'Guardando...');
    try {
        await api('/api/cargos', {
            method: 'POST',
            body: JSON.stringify({ nombre: f.nombre.value, salario: Number(f.salario.value) })
        });
        toast('Cargo creado exitosamente.');
        f.reset();
        await cargarCargos();
    } catch (e) { toast(e.message, true); }
    finally { setButtonBusy(submitButton, false); }
});

async function cambiarEstadoEmpleado(id, activar) {
    try {
        await api(`/api/empleados/${id}/${activar ? 'activar' : 'inactivar'}`, { method: 'PATCH' });
        toast(activar ? 'Empleado activado.' : 'Empleado inactivado (borrado lógico).');
        await cargarEmpleados();
    } catch (e) { toast(e.message, true); }
}

function abrirModalCargo(idEmpleado) {
    const emp = cacheEmpleados.find(e => e.idEmpleado === idEmpleado);
    const opciones = cacheCargos.map(c =>
        `<option value="${c.idCargo}" ${c.idCargo === emp.cargoId ? 'selected' : ''}>${c.nombre} (${fmtCOP(c.salario)})</option>`
    ).join('');
    abrirModal(`Asignar Cargo y Salario — ${emp.nombres} ${emp.apellidos}`, `
        <form id="modal-form-cargo" class="form-grid">
            <div class="field full"><label>Nuevo Cargo</label><select name="cargoId">${opciones}</select></div>
            <div class="field full"><label>Salario</label><input type="number" step="0.01" name="salario" value="${emp.salario}" required /></div>
            <div class="field full actions"><button class="btn btn-primary" type="submit">Actualizar Cargo</button></div>
        </form>
    `);
    document.getElementById('modal-form-cargo').onsubmit = async (ev) => {
        ev.preventDefault();
        try {
            await api(`/api/empleados/${idEmpleado}/cargo`, {
                method: 'PATCH',
                body: JSON.stringify({ cargoId: Number(ev.target.cargoId.value), salario: Number(ev.target.salario.value) })
            });
            toast('Cargo y salario actualizados.');
            cerrarModal();
            cargarEmpleados();
        } catch (e) { toast(e.message, true); }
    };
}

function abrirModalActualizacionOtp(idEmpleado) {
    const emp = cacheEmpleados.find(e => e.idEmpleado === idEmpleado);
    const opciones = cacheCargos.map(c =>
        `<option value="${c.idCargo}" ${c.idCargo === emp.cargoId ? 'selected' : ''}>${c.nombre}</option>`
    ).join('');
    abrirModal(`Actualizar Datos con Firma OTP — ${emp.nombres} ${emp.apellidos}`, `
        <p class="muted">El cambio quedará en estado <strong>pendiente de firma</strong> y no se aplicará hasta que el empleado ingrese el código OTP enviado a su WhatsApp (${emp.celular}).</p>
        <form id="modal-form-act" class="form-grid">
            <div class="field"><label>Nombres</label><input name="nombresNuevo" value="${emp.nombres}" required /></div>
            <div class="field"><label>Apellidos</label><input name="apellidosNuevo" value="${emp.apellidos}" required /></div>
            <div class="field"><label>Celular</label><input name="celularNuevo" value="${emp.celular}" required /></div>
            <div class="field"><label>Correo</label><input type="email" name="correoNuevo" value="${emp.correo || ''}" /></div>
            <div class="field full"><label>Dirección</label><input name="direccionNuevo" value="${emp.direccion || ''}" /></div>
            <div class="field"><label>Cargo</label><select name="cargoIdNuevo">${opciones}</select></div>
            <div class="field"><label>Salario</label><input type="number" step="0.01" name="salarioNuevo" value="${emp.salario}" required /></div>
            <div class="field full actions"><button class="btn btn-primary" type="submit">Enviar Solicitud y Generar OTP</button></div>
        </form>
    `);
    document.getElementById('modal-form-act').onsubmit = async (ev) => {
        ev.preventDefault();
        const f = ev.target;
        try {
            const resp = await api('/api/actualizaciones', {
                method: 'POST',
                body: JSON.stringify({
                    idEmpleado,
                    nombresNuevo: f.nombresNuevo.value,
                    apellidosNuevo: f.apellidosNuevo.value,
                    celularNuevo: f.celularNuevo.value,
                    correoNuevo: f.correoNuevo.value || null,
                    direccionNuevo: f.direccionNuevo.value || null,
                    cargoIdNuevo: Number(f.cargoIdNuevo.value),
                    salarioNuevo: Number(f.salarioNuevo.value)
                })
            });
            toast(resp.mensaje);
            cerrarModal();
            document.querySelector('[data-tab="firmas"]').click();
        } catch (e) { toast(e.message, true); }
    };
}

// ======================== TAB 3: FONDO Y AHORRO ========================
document.getElementById('afi-fecha').valueAsDate = new Date();

async function cargarAfiliaciones(showSuccess = false) {
    try {
        const list = await api('/api/afiliaciones');
        document.getElementById('tbl-afiliaciones').innerHTML = list.map(a => `
            <tr>
                <td>${a.idAfiliacion}</td>
                <td>${a.documento}</td>
                <td>${a.nombreCompleto}</td>
                <td>${a.fechaAfiliacion}</td>
                <td>${fmtCOP(a.aporteMensual)}</td>
                <td><strong>${fmtCOP(a.saldoAhorro)}</strong></td>
                <td>${a.activa ? badgeEstado('Activa') : badgeEstado('Inactiva')}</td>
                <td class="actions">
                    <button class="btn btn-sm btn-primary" onclick="registrarAporte(${a.idAfiliacion}, ${a.aporteMensual})">Registrar Aporte</button>
                    <button class="btn btn-sm btn-info" onclick="verEstadoCuenta(${a.idEmpleado})">Estado de Cuenta</button>
                </td>
            </tr>
        `).join('');
        if (showSuccess) toast('Datos de afiliaciones actualizados correctamente.');
    } catch (e) { toast(e.message, true); }
}

document.getElementById('form-afiliar').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const f = ev.target;
    const submitButton = f.querySelector('button[type="submit"]');
    setButtonBusy(submitButton, true, 'Afiliando...');
    try {
        await api('/api/afiliaciones', {
            method: 'POST',
            body: JSON.stringify({
                idEmpleado: Number(f.idEmpleado.value),
                fechaAfiliacion: f.fechaAfiliacion.value,
                aporteMensual: Number(f.aporteMensual.value)
            })
        });
        toast('Empleado afiliado al fondo correctamente.');
        f.reset();
        document.getElementById('afi-fecha').valueAsDate = new Date();
        await cargarAfiliaciones();
    } catch (e) { toast(e.message, true); }
    finally { setButtonBusy(submitButton, false); }
});

async function registrarAporte(idAfiliacion, sugerido) {
    abrirModal(`Registrar Aporte — Afiliación #${idAfiliacion}`, `
        <form id="modal-form-aporte" class="form-grid">
            <div class="field full">
                <label>Valor del aporte mensual</label>
                <input type="number" name="valor" min="1" step="0.01" value="${sugerido}" required />
            </div>
            <div class="field full actions">
                <button class="btn btn-primary" type="submit">Registrar Aporte</button>
            </div>
        </form>
    `);

    document.getElementById('modal-form-aporte').onsubmit = async (ev) => {
        ev.preventDefault();
        const submitButton = ev.target.querySelector('button[type="submit"]');
        const valor = Number(ev.target.valor.value);
        if (!Number.isFinite(valor) || valor <= 0) {
            toast('Ingresa un valor de aporte mayor que cero.', true);
            return;
        }
        setButtonBusy(submitButton, true, 'Registrando...');
        try {
            await api(`/api/afiliaciones/${idAfiliacion}/aportes`, {
                method: 'POST',
                body: JSON.stringify({ valor })
            });
            toast('Aporte registrado y saldo de ahorro actualizado.');
            cerrarModal();
            await cargarAfiliaciones();
        } catch (e) {
            toast(e.message, true);
        } finally {
            setButtonBusy(submitButton, false);
        }
    };
}

async function verEstadoCuenta(idEmpleado) {
    const box = document.getElementById('estado-cuenta-box');
    box.className = 'info-box';
    box.innerHTML = 'Consultando estado de cuenta...';
    try {
        const ec = await api(`/api/afiliaciones/empleado/${idEmpleado}/estado-cuenta`);
        const presHtml = (ec.prestamos || []).length === 0
            ? '<p class="muted">No registra préstamos.</p>'
            : `<table><thead><tr><th>#</th><th>Tipo</th><th>Monto</th><th>Cuota</th><th>Estado</th></tr></thead><tbody>` +
              ec.prestamos.map(p => `<tr><td>#${p.idPrestamo}</td><td>${p.tipoNombre}</td><td>${fmtCOP(p.monto)}</td><td>${fmtCOP(p.cuotaMensual)}</td><td>${badgeEstado(p.estado)}</td></tr>`).join('') +
              `</tbody></table>`;

        box.className = '';
        box.innerHTML = `
            <div class="info-box" style="margin-top:0">
                <strong>${ec.empleado.nombres} ${ec.empleado.apellidos}</strong> (${ec.empleado.cargoNombre})<br/>
                Salario: <strong>${fmtCOP(ec.empleado.salario)}</strong> |
                Aporte Mensual: <strong>${fmtCOP(ec.afiliacion.aporteMensual)}</strong> |
                Saldo Ahorro: <strong>${fmtCOP(ec.afiliacion.saldoAhorro)}</strong>
            </div>
            <div class="mt-12">${presHtml}</div>
            ${ec.aviso ? `<div class="info-box mt-12">${ec.aviso}</div>` : ''}
        `;
    } catch (e) {
        box.className = 'empty-state';
        box.textContent = 'No fue posible consultar el estado de cuenta.';
        toast(e.message, true);
    }
}

// ======================== TAB 4: PRESTAMOS ========================

try {
        const tipos = await api('/api/tipos-prestamo');
        document.getElementById('pre-tipo-select').innerHTML = tipos.map(t =>
            `<option value="${t.idTipo}">${t.nombre} (Máx ${fmtCOP(t.montoMax)} | ${t.plazoMax}m | ${t.tasa}%)</option>`
        ).join('');
        document.getElementById('tbl-tipos-prestamo').innerHTML = tipos.map(t => `
            <tr>
                <td>${t.nombre}</td>
                <td>${fmtCOP(t.montoMax)}</td>
                <td>${t.plazoMax} m</td>
                <td>${t.tasa}%</td>
                <td><button class="btn btn-sm btn-secondary" onclick='editarTipo(${JSON.stringify(t)})'>Editar</button></td>
            </tr>
        `).join('');
    } catch (e) { toast(e.message, true); }
}

function editarTipo(t) {
    document.getElementById('tipo-edit-id').value = t.idTipo;
    document.getElementById('tipo-edit-nombre').value = t.nombre;
    document.getElementById('tipo-edit-monto').value = t.montoMax;
    document.getElementById('tipo-edit-plazo').value = t.plazoMax;
    document.getElementById('tipo-edit-tasa').value = t.tasa;
    document.getElementById('tipo-edit-nombre').focus();
    toast(`Editando el tipo ${t.nombre}. Modifica los datos y pulsa Guardar.`);
}

document.getElementById('form-tipo-prestamo').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const id = document.getElementById('tipo-edit-id').value;
    const submitButton = ev.target.querySelector('button[type="submit"]');
    const payload = {
        nombre: document.getElementById('tipo-edit-nombre').value,
        montoMax: Number(document.getElementById('tipo-edit-monto').value),
        plazoMax: Number(document.getElementById('tipo-edit-plazo').value),
        tasa: Number(document.getElementById('tipo-edit-tasa').value)
    };
    if (!payload.nombre.trim() || payload.montoMax <= 0 || payload.plazoMax <= 0 || payload.tasa < 0) {
        toast('Completa nombre, monto, plazo y una tasa válida.', true);
        return;
    }
    setButtonBusy(submitButton, true, 'Guardando...');
    try {
        await api(id ? `/api/tipos-prestamo/${id}` : '/api/tipos-prestamo', {
            method: id ? 'PUT' : 'POST',
            body: JSON.stringify(payload)
        });
        toast('Parámetros del tipo de préstamo guardados.');
        ev.target.reset();
        document.getElementById('tipo-edit-id').value = '';
        await cargarTiposPrestamo();
    } catch (e) { toast(e.message, true); }
    finally { setButtonBusy(submitButton, false); }
});

async function simularPrestamo() {
    const idTipo = document.getElementById('pre-tipo-select').value;
    const monto = document.getElementById('pre-monto').value;
    const plazo = document.getElementById('pre-plazo').value;
    if (!idTipo || !monto || !plazo) {
        toast('Completa tipo, monto y plazo para simular.', true);
        return;
    }
    if (Number(monto) <= 0 || Number(plazo) <= 0) {
        toast('El monto y el plazo deben ser mayores que cero.', true);
        return;
    }
    try {
        const sim = await api(`/api/prestamos/simular?idTipo=${idTipo}&monto=${monto}&plazoMeses=${plazo}`);
        const box = document.getElementById('simulacion-resultado');
        box.classList.remove('hidden');
        box.innerHTML = `
            <strong>Simulación (${sim.tipo} - ${sim.tasaMensual}% mensual):</strong>
            Cuota fija mensual: <strong>${fmtCOP(sim.cuotaMensual)}</strong> durante ${sim.plazoMeses} meses.
            <button type="button" class="btn btn-sm btn-info" style="margin-left:8px" onclick='mostrarTablaAmortizacion("Simulación de Amortización", ${JSON.stringify(sim.planPagos)})'>Ver Tabla</button>
        `;
    } catch (e) { toast(e.message, true); }
}

document.getElementById('form-prestamo').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const f = ev.target;
    const submitButton = f.querySelector('button[type="submit"]');
    setButtonBusy(submitButton, true, 'Radicando...');
    try {
        const p = await api('/api/prestamos', {
            method: 'POST',
            body: JSON.stringify({
                idEmpleado: Number(f.idEmpleado.value),
                idTipo: Number(f.idTipo.value),
                monto: Number(f.monto.value),
                plazoMeses: Number(f.plazoMeses.value),
                descuentaNomina: f.descuentaNomina.value === 'true'
            })
        });
        toast(`Préstamo #${p.idPrestamo} solicitado. Cuota mensual: ${fmtCOP(p.cuotaMensual)}.`);
        f.reset();
        await cargarPrestamos();
    } catch (e) { toast(e.message, true); }
    finally { setButtonBusy(submitButton, false); }
});

async function cargarPrestamos() {
    try {
        const estado = document.getElementById('pre-filtro-estado').value;
        const list = await api(`/api/prestamos${estado ? '?estado=' + estado : ''}`);
        document.getElementById('tbl-prestamos').innerHTML = list.map(p => `
            <tr>
                <td>#${p.idPrestamo}</td>
                <td>${p.nombreEmpleado}</td>
                <td>${p.tipoNombre}</td>
                <td>${fmtCOP(p.monto)}</td>
                <td>${p.plazoMeses}m</td>
                <td>${p.tasa}%</td>
                <td><strong>${fmtCOP(p.cuotaMensual)}</strong></td>
                <td>
                    <button class="btn btn-sm btn-secondary" onclick="toggleLibranza(${p.idPrestamo}, ${!p.descuentaNomina})">
                        ${p.descuentaNomina ? 'Sí (Cambiar)' : 'No (Cambiar)'}
                    </button>
                </td>
                <td>${badgeEstado(p.estado)}</td>
                <td class="actions">
                    <button class="btn btn-sm btn-info" onclick="verPlanPago(${p.idPrestamo})">Plan Pagos</button>
                    <button class="btn btn-sm btn-warning" onclick="enviarOtpPrestamo(${p.idPrestamo}, 'empleado')">OTP Emp.</button>
                    <button class="btn btn-sm btn-warning" onclick="enviarOtpPrestamo(${p.idPrestamo}, 'gerente')">OTP Ger.</button>
                    <button class="btn btn-sm btn-secondary" onclick="verDocumentoPrestamo(${p.idPrestamo})">Documento</button>
                    <button class="btn btn-sm btn-primary" onclick="descargarPdf(${p.idPrestamo})">PDF</button>
                </td>
            </tr>
        `).join('');
    } catch (e) { toast(e.message, true); }
}

async function verPlanPago(idPrestamo) {
    try {
        const plan = await api(`/api/prestamos/${idPrestamo}/plan-pago`);
        mostrarTablaAmortizacion(`Plan de Pagos — Préstamo #${idPrestamo}`, plan);
    } catch (e) { toast(e.message, true); }
}

function mostrarTablaAmortizacion(titulo, filas) {
    const html = `
        <div class="table-wrap">
            <table>
                <thead><tr><th>Cuota</th><th>Valor Cuota</th><th>Abono Capital</th><th>Interés</th><th>Saldo</th><th>Estado</th></tr></thead>
                <tbody>
                    ${filas.map(f => `
                        <tr>
                            <td>${f.numeroCuota}</td>
                            <td>${fmtCOP(f.valorCuota)}</td>
                            <td>${fmtCOP(f.abonoCapital)}</td>
                            <td>${fmtCOP(f.interes)}</td>
                            <td>${fmtCOP(f.saldo)}</td>
                            <td>${f.pagada ? badgeEstado('Pagada') : badgeEstado('Pendiente')}</td>
                        </tr>
                    `).join('')}
                </tbody>
            </table>
        </div>
    `;
    abrirModal(titulo, html);
}

async function toggleLibranza(idPrestamo, nuevoEstado) {
    try {
        await api(`/api/prestamos/${idPrestamo}/libranza?descuenta=${nuevoEstado}`, { method: 'PATCH' });
        toast(`Libranza actualizada para el préstamo #${idPrestamo}.`);
        cargarPrestamos();
    } catch (e) { toast(e.message, true); }
}

async function enviarOtpPrestamo(idPrestamo, firmante) {
    try {
        const res = await api(`/api/firmas/prestamo/${idPrestamo}/enviar-${firmante}`, { method: 'POST' });
        toast(`OTP enviado por WhatsApp al ${firmante} (${res.celularDestino}). Firma #${res.idFirma}.`);
        document.querySelector('[data-tab="firmas"]').click();
    } catch (e) { toast(e.message, true); }
}

async function verDocumentoPrestamo(idPrestamo) {
    try {
        const doc = await api(`/api/firmas/prestamo/${idPrestamo}/documento`);
        const p = doc.prestamo;
        const firmasHtml = (doc.firmas || []).map(f => `
            <li><strong>${f.firmante.toUpperCase()}</strong> (${f.nombreFirmante}): ${badgeEstado(f.estado)}
            ${f.firmadoEl ? ' el ' + f.firmadoEl.replace('T', ' ') : ''}</li>
        `).join('');
        abrirModal(`Documento del Préstamo #${idPrestamo}`, `
            <div class="info-box" style="margin-top:0">
                <strong>Solicitante:</strong> ${p.nombre_empleado} (Doc: ${p.documento})<br/>
                <strong>Préstamo:</strong> ${p.tipo_nombre} por ${fmtCOP(p.monto)} a ${p.plazo_meses} meses (${p.tasa}% mensual)<br/>
                <strong>Cuota mensual:</strong> ${fmtCOP(p.cuota_mensual)} | <strong>Estado:</strong> ${p.estado}
            </div>
            <h4>Bloque de Firmas</h4>
            <ul>${firmasHtml || '<li class="muted">Sin firmas enviadas aún.</li>'}</ul>
            <div class="actions">
                <button class="btn btn-primary" onclick="descargarPdf(${idPrestamo})">Exportar PDF Firmado</button>
            </div>
        `);
    } catch (e) { toast(e.message, true); }
}

async function descargarPdf(idPrestamo) {
    try {
        const res = await fetch(`/api/firmas/prestamo/${idPrestamo}/pdf`);
        if (!res.ok) {
            const err = await res.json();
            throw new Error(err.mensaje || err.message || 'No se pudo generar el PDF.');
        }
        const blob = await res.blob();
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `pagare_fem_prestamo_${idPrestamo}.pdf`;
        a.click();
        URL.revokeObjectURL(url);
        toast('PDF firmado generado y descargado correctamente.');
    } catch (e) { toast(e.message, true); }
}

// ======================== TAB 5: FIRMAS OTP Y WHATSAPP ========================
async function cargarFirmas(showSuccess = false) {
    try {
        const list = await api('/api/firmas');
        document.getElementById('tbl-firmas').innerHTML = list.map(f => `
            <tr>
                <td>#${f.idFirma}</td>
                <td>${f.docTipo}</td>
                <td>#${f.referenciaId}</td>
                <td>${f.firmante} (${f.nombreFirmante || ''})</td>
                <td>${f.intentosFallidos}/3</td>
                <td>${badgeEstado(f.estado)}</td>
                <td>
                    ${f.estado === 'pendiente'
                        ? `<div class="inline-controls">
                             <input type="text" id="otp-in-${f.idFirma}" maxlength="6" placeholder="6 dígitos" style="width:92px" />
                             <button class="btn btn-sm btn-primary" onclick="validarOtp(${f.idFirma})">Firmar</button>
                           </div>`
                        : (f.firmadoEl ? f.firmadoEl.replace('T', ' ').substring(0, 19) : '-')}
                </td>
            </tr>
        `).join('');
        if (showSuccess) toast('Solicitudes de firma actualizadas correctamente.');
    } catch (e) { toast(e.message, true); }
}

async function validarOtp(idFirma) {
    const input = document.getElementById(`otp-in-${idFirma}`);
    const codigoOtp = (input?.value || '').trim();
    if (!/^\d{6}$/.test(codigoOtp)) {
        toast('Ingresa un código OTP de 6 dígitos.', true);
        return;
    }
    const button = document.querySelector(`#otp-in-${idFirma} + button`);
    setButtonBusy(button, true, 'Verificando...');
    try {
        const res = await api('/api/firmas/validar', {
            method: 'POST',
            body: JSON.stringify({ idFirma, codigoOtp })
        });
        toast(res.mensaje);
    } catch (e) {
        toast(e.message, true);
    } finally {
        setButtonBusy(button, false);
        cargarFirmas();
        cargarActualizaciones();
        cargarWhatsappLog();
    }
}

async function cargarActualizaciones() {
    try {
        const list = await api('/api/actualizaciones');
        document.getElementById('tbl-actualizaciones').innerHTML = list.map(a => `
            <tr>
                <td>#${a.id_actualizacion}</td>
                <td>${a.empleado_actual}</td>
                <td>${a.celular_nuevo} / ${a.direccion_nuevo || '-'}</td>
                <td>${badgeEstado(a.estado)}</td>
                <td>#${a.ultima_firma_id || '-'}</td>
            </tr>
        `).join('');
    } catch (e) { toast(e.message, true); }
}

async function cargarWhatsappLog(showSuccess = false) {
    try {
        const msgs = await api('/api/firmas/whatsapp-log');
        const container = document.getElementById('whatsapp-feed');
        if (!msgs.length) {
            container.innerHTML = '<div class="empty-state">Aún no se han enviado mensajes en esta sesión. Envía un OTP desde Empleados o Préstamos para verlo aquí.</div>';
            return;
        }
        container.innerHTML = msgs.map(m => `
            <div class="wa-bubble">
                <div class="wa-meta">${m.fechaHora.replace('T', ' ').substring(0, 19)} • Para: <strong>${m.destinatario}</strong> (${m.celularDestino}) • [${m.proveedor}]</div>
                <div class="wa-msg">${m.mensaje}</div>
            </div>
        `).join('');
        if (showSuccess) toast('Bandeja de WhatsApp actualizada correctamente.');
    } catch (e) { toast(e.message, true); }
}

// ======================== TAB 6: NOMINA Y REPORTES ========================
async function generarNomina() {
    const periodo = document.getElementById('nomina-periodo').value.trim();
    if (!/^\d{4}-(0[1-9]|1[0-2])$/.test(periodo)) {
        toast('Ingresa el período con formato AAAA-MM.', true);
        return;
    }
    const button = [...document.querySelectorAll('#tab-nomina button')]
        .find(b => b.textContent.includes('Generar Descuentos'));
    setButtonBusy(button, true, 'Generando...');
    try {
        const res = await api('/api/nomina/generar', {
            method: 'POST',
            body: JSON.stringify({ periodo })
        });
        toast(`Nómina ${periodo}: ${res.aportesGenerados} aportes y ${res.cuotasGeneradas} cuotas generadas (omitidos sin doble firma: ${res.omitidosSinDobleFirma}).`);
        renderReporteNomina(res.reporte);
    } catch (e) { toast(e.message, true); }
    finally { setButtonBusy(button, false); }
}

async function consultarNomina() {
    const periodo = document.getElementById('nomina-periodo').value.trim();
    try {
        const rep = await api(`/api/nomina/reporte?periodo=${encodeURIComponent(periodo)}`);
        renderReporteNomina(rep);
    } catch (e) { toast(e.message, true); }
}

function renderReporteNomina(rep) {
    document.getElementById('nomina-resumen').innerHTML = `
        <div class="kpi-card"><div class="kpi-label">Período Consultado</div><div class="kpi-value">${rep.periodo}</div></div>
        <div class="kpi-card"><div class="kpi-label">Empleados Descontados</div><div class="kpi-value">${rep.porEmpleado.length}</div></div>
        <div class="kpi-card"><div class="kpi-label">Total Recaudado en el Período</div><div class="kpi-value">${fmtCOP(rep.totalRecaudado)}</div></div>
    `;
    document.getElementById('tbl-nomina-empleado').innerHTML = rep.porEmpleado.map(r => `
        <tr>
            <td>${r.documento}</td>
            <td>${r.empleado}</td>
            <td>${fmtCOP(r.total_aporte)}</td>
            <td>${fmtCOP(r.total_cuotas)}</td>
            <td><strong>${fmtCOP(r.total_descuento)}</strong></td>
        </tr>
    `).join('');
}

async function cargarReporteTipoEstado() {
    try {
        const rows = await api('/api/prestamos/reportes/tipo-estado');
        document.getElementById('tbl-reporte-tipo-estado').innerHTML = rows.map(r => `
            <tr>
                <td>${r.tipo_prestamo}</td>
                <td>${badgeEstado(r.estado)}</td>
                <td>${r.cantidad}</td>
                <td>${fmtCOP(r.total_monto)}</td>
                <td>${fmtCOP(r.total_cuotas)}</td>
            </tr>
        `).join('');
    } catch (e) { toast(e.message, true); }
}

function abrirModal(titulo, html) {
    document.getElementById('modal-title').textContent = titulo;
    document.getElementById('modal-body').innerHTML = html;
    document.getElementById('modal-overlay').classList.remove('hidden');
}

function cerrarModal() {
    document.getElementById('modal-overlay').classList.add('hidden');
}

// Carga inicial
cargarResumen();
cargarCargos();
cargarEmpleados();
