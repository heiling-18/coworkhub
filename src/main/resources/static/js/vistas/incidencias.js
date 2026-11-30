// Vista "Incidencias": resumen por tipo y listado de incidencias por sala (ADMIN y RECEPTIONIST)
import { GET } from '../api.js';
import { esc, fecha, hora, TIPOS_INCIDENCIA, toastError } from '../ui.js';

let contenedorActual;

export async function render(contenedor) {
  contenedorActual = contenedor;
  const salas = await GET('/api/salas');
  if (!salas.length) {
    contenedor.innerHTML = '<div class="tarjeta"><p class="vacio">No hay salas registradas.</p></div>';
    return;
  }

  contenedor.innerHTML = `
    <div class="encabezado">
      <div>
        <h2>Incidencias por sala</h2>
        <p>Consulta el resumen por tipo y los reportes registrados en cada sala.</p>
      </div>
    </div>
    <div class="tarjeta">
      <div class="filtros">
        <div style="min-width:260px">
          <label for="f-sala-inc">Sala</label>
          <select id="f-sala-inc">
            ${salas.map(s => `<option value="${s.id}">${esc(s.nombre)} · ${esc(s.sedeNombre)}</option>`).join('')}
          </select>
        </div>
      </div>
      <div id="resumen-incidencias"></div>
      <div id="tabla-incidencias"></div>
    </div>`;

  contenedor.querySelector('#f-sala-inc').addEventListener('change', cargar);
  await cargar();
}

async function cargar() {
  const salaId = contenedorActual.querySelector('#f-sala-inc').value;
  const cajaResumen = contenedorActual.querySelector('#resumen-incidencias');
  const cajaTabla = contenedorActual.querySelector('#tabla-incidencias');
  try {
    const [resumen, lista] = await Promise.all([
      GET(`/api/salas/${salaId}/incidencias/resumen`),
      GET(`/api/salas/${salaId}/incidencias`)
    ]);

    const tipos = Object.entries(resumen.porTipo ?? {});
    cajaResumen.innerHTML = `
      <div class="rejilla" style="margin-bottom:1rem">
        <div class="estadistica">
          <div class="valor">${resumen.total}</div>
          <div class="etiqueta">Total en ${esc(resumen.salaNombre)}</div>
        </div>
        ${tipos.map(([tipo, cantidad]) => `
          <div class="estadistica">
            <div class="valor">${cantidad}</div>
            <div class="etiqueta">${esc(TIPOS_INCIDENCIA[tipo] ?? tipo)}</div>
          </div>`).join('')}
      </div>`;

    cajaTabla.innerHTML = lista.length ? `
      <div class="tabla-contenedor">
        <table>
          <thead><tr><th>#</th><th>Fecha</th><th>Reserva</th><th>Miembro</th><th>Tipo</th><th>Descripción</th></tr></thead>
          <tbody>
            ${lista.map(i => `
              <tr>
                <td>${i.id}</td>
                <td>${esc(fecha(i.creadaEn))} ${hora(i.creadaEn)}</td>
                <td>#${i.reservaId}</td>
                <td>${esc(i.miembroNombre)}</td>
                <td><span class="insignia inactiva">${esc(TIPOS_INCIDENCIA[i.tipo] ?? i.tipo)}</span></td>
                <td>${esc(i.descripcion)}</td>
              </tr>`).join('')}
          </tbody>
        </table>
      </div>` : '<p class="vacio">Esta sala no tiene incidencias registradas.</p>';
  } catch (e) {
    toastError(e);
  }
}
