// Panel, sección Temporadas: formulario con un precio por casa y lista de períodos.
(function () {
    'use strict';

    // "Ver precios": despliega la fila con el precio de cada casa
    document.querySelectorAll('[data-ver-precios]').forEach(function (boton) {
        boton.addEventListener('click', function () {
            var fila = document.getElementById(boton.dataset.verPrecios);
            fila.hidden = !fila.hidden;
            boton.setAttribute('aria-expanded', String(!fila.hidden));
            boton.textContent = fila.hidden ? 'Ver precios' : 'Ocultar';
        });
    });

    var casas = document.querySelectorAll('.temp-casa');
    var guardar = document.getElementById('temp-guardar');
    if (!guardar) return;

    var formulario = guardar.form;

    // ¿La casa ya tiene otro período entre esas fechas? Las fechas AAAA-MM-DD se comparan como texto.
    function estaOcupada(casa, desde, hasta) {
        if (!desde || !hasta || !casa.dataset.rangos) return false;
        return casa.dataset.rangos.split(',').some(function (rango) {
            var partes = rango.split(':');
            return desde <= partes[1] && hasta >= partes[0];
        });
    }

    function contarCasas() {
        var cantidad = 0;
        casas.forEach(function (casa) {
            var campo = casa.querySelector('input');
            if (!campo.disabled && campo.value.trim() !== '') cantidad++;
        });
        guardar.textContent = cantidad === 0 ? 'Guardar período'
            : 'Guardar para ' + cantidad + (cantidad === 1 ? ' casa' : ' casas');
    }

    // Una casa ocupada y sin precio no se puede cargar. Si ya tenía precio, el casillero queda
    // a la vista (marcado) para borrarlo o cambiar las fechas: así nunca se descarta en silencio.
    function revisarFechas() {
        var desde = formulario.elements.desde.value;
        var hasta = formulario.elements.hasta.value;
        casas.forEach(function (casa) {
            var campo = casa.querySelector('input');
            var aviso = casa.querySelector('.temp-ocupada');
            var ocupada = estaOcupada(casa, desde, hasta);
            var vacio = campo.value.trim() === '';
            campo.disabled = ocupada && vacio;
            campo.hidden = ocupada && vacio;
            campo.classList.toggle('con-conflicto', ocupada && !vacio);
            aviso.hidden = !ocupada;
        });
        contarCasas();
    }

    formulario.elements.desde.addEventListener('change', revisarFechas);
    formulario.elements.hasta.addEventListener('change', revisarFechas);
    casas.forEach(function (casa) {
        casa.querySelector('input').addEventListener('input', contarCasas);
        casa.querySelector('input').addEventListener('change', revisarFechas);
    });

    // "Mismo precio para todas": completa los casilleros disponibles
    var mismo = document.getElementById('temp-mismo');
    function aplicar() {
        if (mismo.value.trim() === '') {
            mismo.focus();
            return;
        }
        casas.forEach(function (casa) {
            var campo = casa.querySelector('input');
            if (!campo.disabled) campo.value = mismo.value;
        });
        revisarFechas();
    }
    document.getElementById('temp-aplicar').addEventListener('click', aplicar);
    mismo.addEventListener('keydown', function (evento) {
        if (evento.key === 'Enter') {
            evento.preventDefault(); // Enter acá aplica el precio, no guarda el formulario
            aplicar();
        }
    });

    revisarFechas();
})();
