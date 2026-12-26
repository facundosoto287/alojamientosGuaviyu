const fotos = document.querySelectorAll(".foto-galeria");

const visor = document.getElementById("visorImagen");
const imagenAmpliada = document.getElementById("imagenAmpliada");

const cerrarVisor = document.getElementById("cerrarVisor");
const imagenAnterior = document.getElementById("imagenAnterior");
const imagenSiguiente = document.getElementById("imagenSiguiente");

let indiceActual = 0;


/* Abrir una imagen */
fotos.forEach((foto, indice) => {

    foto.addEventListener("click", () => {

        indiceActual = indice;

        mostrarImagen();

        visor.classList.add("activo");
    });

});


/* Mostrar imagen actual */
function mostrarImagen() {

    imagenAmpliada.src = fotos[indiceActual].dataset.grande || fotos[indiceActual].src;
    imagenAmpliada.alt = fotos[indiceActual].alt;
}


/* Imagen siguiente */
imagenSiguiente.addEventListener("click", () => {

    indiceActual++;

    if (indiceActual >= fotos.length) {
        indiceActual = 0;
    }

    mostrarImagen();
});


/* Imagen anterior */
imagenAnterior.addEventListener("click", () => {

    indiceActual--;

    if (indiceActual < 0) {
        indiceActual = fotos.length - 1;
    }

    mostrarImagen();
});


/* Cerrar */
cerrarVisor.addEventListener("click", () => {

    visor.classList.remove("activo");
});


/* Cerrar tocando el fondo */
visor.addEventListener("click", (evento) => {

    if (evento.target === visor) {
        visor.classList.remove("activo");
    }

});

const fechasOcupadas = new Set();

document
    .querySelectorAll(".reserva-confirmada")
    .forEach(reserva => {

        const ingreso = new Date(reserva.dataset.ingreso + "T00:00:00");

        const salida = new Date(reserva.dataset.salida + "T00:00:00");

        const medioDiaExtra = reserva.dataset.medioDia === "true";

        const fechaActual = new Date(ingreso);


        /*Sin medio dia: la fecha de salida queda libre. Con medio día:la fecha de salida también queda ocupada*/

        while (medioDiaExtra ? fechaActual <= salida : fechaActual < salida) {

            fechasOcupadas.add(convertirFecha(fechaActual));

            fechaActual.setDate(fechaActual.getDate() + 1);
        }
    });

/*CALENDARIO DE RESERVA CON LIBRERIA FLATPICKR*/

const inputFechaIngreso = document.getElementById("fechaIngreso");
const inputFechaSalida = document.getElementById("fechaSalida");
const inputFechaIngresoVisible = document.getElementById("fechaIngresoVisible");
const inputFechaSalidaVisible = document.getElementById("fechaSalidaVisible");
const mensajeReserva = document.getElementById("mensajeReserva");


/* Leer las reservas confirmadas enviadas desde el servlet */
const reservasConfirmadas = [];

document
    .querySelectorAll(".reserva-confirmada")
    .forEach(reserva => {

        const ingreso = reserva.dataset.ingreso;

        const salida = reserva.dataset.salida;

        const medioDiaExtra = reserva.dataset.medioDia === "true";


        const ultimoDiaOcupado = new Date(salida + "T00:00:00");


        /*Si NO tiene medio día: salida 22 → ocupamos hasta el 21. Si tiene medio día:salida 22 → ocupamos también el 22.*/
        if (!medioDiaExtra) {
            ultimoDiaOcupado.setDate(ultimoDiaOcupado.getDate() - 1);
        }


        reservasConfirmadas.push({

            from: ingreso,

            to: convertirFecha(ultimoDiaOcupado)
        });
    });


/* Último día que se puede reservar (hoy más el plazo de anticipación) y su mensaje de error: vienen del servidor */
const { fechaMaxima, mensajePlazo, mensajeNochesVerano, mensajeNochesMinimas } = document.getElementById("calendarioReserva").dataset;

/* Estadía mínima: la normal y la de enero y febrero (también vienen del servidor) */
const nochesMinimasNormal = Number(document.getElementById("calendarioReserva").dataset.nochesMinimas);
const nochesMinimasVerano = Number(document.getElementById("calendarioReserva").dataset.nochesMinimasVerano);

/* Noches mínimas de una estadía: las de enero y febrero si alguna de sus noches cae en esos meses */
function nochesMinimas(ingreso, salida) {
    const noche = new Date(ingreso);

    while (noche < salida) {
        const mes = noche.getMonth();   /* 0 = enero, 1 = febrero */

        if (mes === 0 || mes === 1) {
            return nochesMinimasVerano;
        }

        noche.setDate(noche.getDate() + 1);
    }

    return nochesMinimasNormal;
}

/* Crear calendario */
const calendarioReserva = flatpickr("#calendarioReserva", {

    locale: "es",

    mode: "range",

    dateFormat: "Y-m-d",

    minDate: "today",

    inline: true,

    disableMobile: true,

    disable: reservasConfirmadas,

    onDayCreate: function (dObj, dStr, fp, dayElem) {

        const fecha = convertirFecha(dayElem.dateObj);

        if (fechasOcupadas.has(fecha)) {
            dayElem.classList.add("fecha-ocupada");
        }
    },

    onChange: function (fechasSeleccionadas) {

        /* Una fecha fuera del plazo se puede tocar, pero muestra el error y se descarta la selección */
        if (fechasSeleccionadas.some(fecha => convertirFecha(fecha) > fechaMaxima)) {

            mensajeReserva.textContent = mensajePlazo;

            mensajeReserva.hidden = false;

            /* El segundo "false" deja el calendario en el mes que la persona está mirando */
            calendarioReserva.clear(true, false);

            inputFechaIngreso.value = "";
            inputFechaSalida.value = "";

            inputFechaIngresoVisible.value = "";
            inputFechaSalidaVisible.value = "";

            return;
        }

        if (fechasSeleccionadas.length === 1) {

            inputFechaIngreso.value = convertirFecha(fechasSeleccionadas[0]);

            inputFechaIngresoVisible.value = formatearFechaVisible(fechasSeleccionadas[0]);

            inputFechaSalida.value = "";
            inputFechaSalidaVisible.value = "";

            mensajeReserva.hidden = true;
        }

        if (fechasSeleccionadas.length === 2) {

            const ingreso = fechasSeleccionadas[0];
            const salida = fechasSeleccionadas[1];

            const noches = Math.round((salida - ingreso) / 86400000);

            const minimo = nochesMinimas(ingreso, salida);

            if (noches < minimo) {
                /* En enero y febrero el mínimo es más largo y se invita a consultar por WhatsApp */
                mensajeReserva.textContent = minimo > nochesMinimasNormal ? mensajeNochesVerano : mensajeNochesMinimas;

                mensajeReserva.hidden = false;

                /* El segundo "false" deja el calendario en el mes que la persona está mirando */
                calendarioReserva.clear(true, false);

                inputFechaIngreso.value = "";
                inputFechaSalida.value = "";

                inputFechaIngresoVisible.value = "";
                inputFechaSalidaVisible.value = "";

                return;
            }
            mensajeReserva.hidden = true;
            inputFechaIngreso.value = convertirFecha(ingreso);
            inputFechaSalida.value = convertirFecha(salida);
            inputFechaIngresoVisible.value = formatearFechaVisible(ingreso);
            inputFechaSalidaVisible.value = formatearFechaVisible(salida);
        }
    }
});

/* Convertir Date a YYYY-MM-DD */
function convertirFecha(fecha) {

    const anio = fecha.getFullYear();

    const mes = String(fecha.getMonth() + 1).padStart(2, "0");

    const dia = String(fecha.getDate()).padStart(2, "0");

    return `${anio}-${mes}-${dia}`;
}

const botonSolicitar = document.querySelector(".boton-solicitar");

botonSolicitar.addEventListener("click", () => {

    if (!inputFechaIngreso.value || !inputFechaSalida.value) {

        mensajeReserva.textContent =
            "Debes seleccionar una fecha en el calendario.";

        mensajeReserva.hidden = false;

        return;
    }

    const cantidadHuespedes = document.getElementById("cantidadHuespedes").value;

    const alojamientoId = document.getElementById("alojamientoId").value;
    window.location.href =
        `${contextPath}/solicitar-reserva` +
        `?alojamientoId=${alojamientoId}` +
        `&fechaIngreso=${inputFechaIngreso.value}` +
        `&fechaSalida=${inputFechaSalida.value}` +
        `&cantidadHuespedes=${cantidadHuespedes}`;
});

function formatearFechaVisible(fecha) {
    const dia = String(fecha.getDate()).padStart(2, "0");
    const mes = String(fecha.getMonth() + 1).padStart(2, "0");
    const anio = fecha.getFullYear();
    return `${dia}/${mes}/${anio}`;
}

const inputHuespedes = document.getElementById("cantidadHuespedes");
const precioReserva = document.getElementById("precioReserva");

/* Si hoy rige una temporada, su precio (que ya imprimió el JSP) no cambia con la cantidad de huéspedes */
if (inputHuespedes && precioReserva && !precioReserva.dataset.precioTemporada) {
    const convertirPrecio = function (valor) {
        if (valor === undefined || valor === null || valor.trim() === "") {
            return null;
        }
        const numero = parseFloat(valor.replace(",", "."));

        return Number.isNaN(numero) ? null : numero;
    };

    const precioNormal = convertirPrecio(precioReserva.dataset.precioNormal);

    const precio2 = convertirPrecio(precioReserva.dataset.precio2);

    const precio4 = convertirPrecio(precioReserva.dataset.precio4);

    const precio6 = convertirPrecio(precioReserva.dataset.precio6);

    const tienePreciosEspeciales = precio2 !== null && precio4 !== null && precio6 !== null;

    function actualizarPrecio() {

        const huespedes = parseInt(inputHuespedes.value, 10) || 1;

        let precio = precioNormal;

        if (tienePreciosEspeciales) {
            if (huespedes <= 2) {
                precio = precio2;
            } else if (huespedes <= 4) {
                precio = precio4;
            } else {
                precio = precio6;
            }
        }
        // Si no llego el precio, no reemplaza el precio que ya imprimio el JSP
        if (precio === null) {
            return;
        }
        precioReserva.textContent = "$" + precio.toLocaleString("es-UY") + " UY";
    }
    inputHuespedes.addEventListener("input", actualizarPrecio);
    actualizarPrecio();
}

/* Colchón extra: el aviso aparece solo cuando la cantidad de huéspedes ocupa la última plaza */
const avisoColchon = document.getElementById("avisoColchon");

if (avisoColchon && inputHuespedes) {
    const mostrarAvisoColchon = () => {
        avisoColchon.hidden = parseInt(inputHuespedes.value, 10) !== Number(avisoColchon.dataset.desde);
    };

    inputHuespedes.addEventListener("input", mostrarAvisoColchon);
    mostrarAvisoColchon();
}
