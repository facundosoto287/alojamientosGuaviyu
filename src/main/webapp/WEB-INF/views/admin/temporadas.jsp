<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ include file="layout-top.jspf" %>

<nav class="migas" aria-label="Ruta"><a href="${base}/inicio">Inicio</a> <span>/</span> Temporadas</nav>

<div class="pagina-titulo">
    <div>
        <h1>Temporadas</h1>
        <p class="muted">Elegí la temporada y las fechas una sola vez, y poné el precio por noche de cada casa.</p>
    </div>
    <a class="btn btn-primario" href="${base}/temporadas?alojamiento=${alojamientoSel}#form-periodo">+ Nuevo período</a>
</div>

<%-- ============ Calendario de doce meses de un alojamiento ============ --%>
<c:if test="${not empty alojamientoSel}">
    <section class="tarjeta">
        <div class="temp-cabecera">
            <h2>Calendario de temporadas</h2>
            <form action="${base}/temporadas" method="get" class="temp-selector">
                <label for="sel-temporada">Alojamiento</label>
                <select id="sel-temporada" name="alojamiento" data-autoenviar>
                    <c:forEach var="a" items="${alojamientos}">
                        <option value="${a.id}" ${a.id == alojamientoSel ? 'selected' : ''}><c:out value="${a.nombre}"/></option>
                    </c:forEach>
                </select>
                <noscript><button type="submit" class="btn btn-secundario">Ver</button></noscript>
            </form>
            <p class="temp-hoy">
                Hoy, ${hoyTexto}:
                <c:choose>
                    <c:when test="${not empty actual}">
                        <strong>temporada ${fn:toLowerCase(actual.tipo.nombre)}</strong>, hasta el ${actual.hastaTexto}
                    </c:when>
                    <c:otherwise><strong>sin temporada</strong>, se usa el precio base</c:otherwise>
                </c:choose>
            </p>
        </div>

        <ol class="temp-barra" aria-label="Temporadas de los próximos doce meses">
            <c:forEach var="s" items="${segmentos}">
                <li class="temp-tramo temp-${s.clase} ${s.vigente ? 'vigente' : ''}" style="width:${s.ancho}%"
                    title="<c:out value='${s.titulo}'/>">
                    <span aria-hidden="true">${s.etiqueta}</span>
                    <span class="solo-lectores"><c:out value="${s.titulo}"/></span>
                </li>
            </c:forEach>
        </ol>
        <div class="temp-meses" aria-hidden="true">
            <c:forEach var="m" items="${marcas}">
                <c:choose>
                    <c:when test="${m.ultima}"><span class="ultima">${m.texto}</span></c:when>
                    <c:otherwise><span style="left:${m.posicion}%">${m.texto}</span></c:otherwise>
                </c:choose>
            </c:forEach>
        </div>

        <ul class="temp-leyenda">
            <li><span class="temp-muestra temp-alta"></span> Alta</li>
            <li><span class="temp-muestra temp-media"></span> Media</li>
            <li><span class="temp-muestra temp-baja"></span> Baja</li>
            <li><span class="temp-muestra vigente"></span> Período vigente</li>
        </ul>
    </section>
</c:if>

<%-- ============ Nuevo período / editar: un precio por casa ============ --%>
<section class="tarjeta temp-formulario" id="form-periodo">
    <h2>${empty form.originales ? 'Nuevo período' : 'Editar período'}</h2>

    <c:choose>
        <c:when test="${empty casas}">
            <p class="vacio">Primero cargá los alojamientos.</p>
        </c:when>
        <c:otherwise>
            <form action="${base}/temporadas" method="post">
                <input type="hidden" name="_csrf" value="${csrf}">
                <input type="hidden" name="accion" value="guardar">
                <input type="hidden" name="originales" value="<c:out value='${form.originales}'/>">
                <input type="hidden" name="calendario" value="${alojamientoSel}">

                <fieldset class="temp-tipos">
                    <legend>Temporada</legend>
                    <c:forEach var="t" items="${tipos}">
                        <label><input type="radio" name="tipo" value="${t}" required ${form.tipo == t.toString() ? 'checked' : ''}> ${t.nombre}</label>
                    </c:forEach>
                </fieldset>

                <div class="temp-fechas">
                    <label class="campo">Desde
                        <input type="date" name="desde" value="<c:out value='${form.desde}'/>" required></label>
                    <label class="campo">Hasta (incluido)
                        <input type="date" name="hasta" value="<c:out value='${form.hasta}'/>" required></label>
                    <label class="campo">Nota (opcional)
                        <input type="text" name="nota" maxlength="100" placeholder="Ej: Vacaciones de verano"
                               value="<c:out value='${form.nota}'/>"></label>
                </div>

                <div class="temp-precios-cabecera">
                    <h3>Precio por noche de cada casa (UYU)</h3>
                    <div class="temp-rellenar">
                        <label for="temp-mismo">Mismo precio para todas:</label>
                        <input type="number" id="temp-mismo" min="1" step="0.01" inputmode="decimal" placeholder="$">
                        <button type="button" class="btn btn-secundario" id="temp-aplicar">Aplicar</button>
                    </div>
                </div>

                <div class="temp-casas" style="--filas:${filasCasas}">
                    <c:forEach var="casa" items="${casas}">
                        <div class="temp-casa" data-rangos="${casa.rangos}">
                            <span class="temp-color" style="background:${casa.color}"></span>
                            <label for="precio_${casa.id}"><c:out value="${casa.nombre}"/></label>
                            <span class="temp-base">base ${casa.base}</span>
                            <div class="temp-casillero">
                                <input type="number" id="precio_${casa.id}" name="precio_${casa.id}" min="1" step="0.01"
                                       inputmode="decimal" placeholder="usa el base" value="<c:out value='${casa.precio}'/>">
                                <small class="temp-ocupada" hidden>Ya tiene un período en esas fechas</small>
                            </div>
                        </div>
                    </c:forEach>
                </div>

                <p class="temp-aviso">Las casas que dejes sin precio siguen con su precio base. Los períodos de una misma casa no pueden superponerse.</p>

                <div class="temp-botones">
                    <button type="submit" class="btn btn-primario" id="temp-guardar">Guardar período</button>
                    <a class="btn btn-secundario" href="${base}/temporadas?alojamiento=${alojamientoSel}">Cancelar</a>
                </div>
            </form>
        </c:otherwise>
    </c:choose>
</section>

<%-- ============ Temporadas cargadas: una fila por temporada y fechas ============ --%>
<section class="tarjeta">
    <div class="tarjeta-cabecera"><h2>Períodos</h2></div>
    <c:choose>
        <c:when test="${empty grupos}">
            <p class="vacio">Todavía no hay períodos cargados: todos los días usan el precio base de cada alojamiento.</p>
        </c:when>
        <c:otherwise>
            <div class="tabla-scroll">
                <table class="tabla temp-tabla">
                    <thead>
                    <tr>
                        <th>Temporada</th><th>Desde</th><th>Hasta</th><th>Casas</th><th>Precio / noche</th>
                        <th class="acciones-col">Acciones</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="g" items="${grupos}">
                        <tr class="${g.vigente ? 'temp-fila-vigente' : ''}">
                            <td><span class="temp-etiqueta temp-${fn:toLowerCase(g.tipo)}">${g.tipo.nombre}</span></td>
                            <td>${g.desdeTexto}</td>
                            <td>${g.hastaTexto}</td>
                            <td>
                                <strong>${g.casasTexto}</strong>
                                <c:if test="${not empty g.nota}"><div class="celda-sub"><c:out value="${g.nota}"/></div></c:if>
                            </td>
                            <td class="temp-precio">${g.precioTexto}</td>
                            <td class="temp-acciones">
                                <button type="button" class="btn btn-secundario" data-ver-precios="precios-${g.primerId}"
                                        aria-expanded="false" aria-controls="precios-${g.primerId}">Ver precios</button>
                                <a class="btn btn-editar"
                                   href="${base}/temporadas?alojamiento=${alojamientoSel}&editar=${g.primerId}#form-periodo">Editar</a>
                                <form action="${base}/temporadas" method="post"
                                      data-confirmar="¿Eliminar la temporada del ${g.desdeTexto} al ${g.hastaTexto}? Se quita de todas las casas de la fila, que vuelven a su precio base.">
                                    <input type="hidden" name="_csrf" value="${csrf}">
                                    <input type="hidden" name="accion" value="eliminar">
                                    <input type="hidden" name="ids" value="${g.ids}">
                                    <input type="hidden" name="calendario" value="${alojamientoSel}">
                                    <button type="submit" class="btn btn-eliminar">Eliminar</button>
                                </form>
                            </td>
                        </tr>
                        <tr class="temp-detalle" id="precios-${g.primerId}" hidden>
                            <td colspan="6">
                                <ul class="temp-chips">
                                    <c:forEach var="e" items="${etiquetas[g.primerId]}">
                                        <li style="background:${e.color}"><c:out value="${e.texto}"/></li>
                                    </c:forEach>
                                </ul>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<script src="${pageContext.request.contextPath}/js/temporadas.js?v=1"></script>
<%@ include file="layout-bottom.jspf" %>
