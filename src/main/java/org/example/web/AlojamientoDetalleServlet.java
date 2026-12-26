package org.example.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.example.Alojamiento;
import org.example.AlojamientoDAO;
import org.example.Servicio;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import org.example.Reserva;
import org.example.ReservaDao;

import jakarta.servlet.http.HttpSession;
import org.example.Cliente;
import org.example.Resena;
import org.example.ResenaDAO;
import org.example.PeriodoTemporada;
import org.example.CalculoPrecio;
import org.example.TemporadaDAO;
import org.example.TipoTemporada;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;


@WebServlet("/alojamiento-detalle")
public class AlojamientoDetalleServlet extends HttpServlet {

    private final AlojamientoDAO alojamientoDAO = new AlojamientoDAO();

    private final ReservaDao ReservaDAO = new ReservaDao();

    private final ResenaDAO resenaDAO = new ResenaDAO();

    private final TemporadaDAO temporadaDAO = new TemporadaDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String idTexto = request.getParameter("id");

        // Si no llega un id, vuelve al listado de alojamientos
        if (idTexto == null || idTexto.isBlank()) {
            response.sendRedirect(request.getContextPath() + "/alojamientos");
            return;
        }

        int id = Integer.parseInt(idTexto);

        try {

            // Buscar el alojamiento seleccionado
            Alojamiento alojamiento = alojamientoDAO.buscarPorIdALO(id);

            if (alojamiento == null) {
                response.sendRedirect(request.getContextPath() + "/alojamientos");
                return;
            }

            List<Reserva> reservasConfirmadas = ReservaDAO.reservasConfirmadasAlojamiento(id);
            request.setAttribute("reservasConfirmadas", reservasConfirmadas);

            // Buscar los servicios asociados a ese alojamiento
            List<Servicio> servicios =
                    alojamientoDAO.verServiciosDeUnAlojamiento(id);

            // ===== Reseñas =====
            List<Resena> resenas = resenaDAO.listarPorAlojamiento(id);
            request.setAttribute("resenas", resenas);
            request.setAttribute("promedioResenas", resenaDAO.promedioPorAlojamiento(id));

            // ¿Quién está mirando la página? Eso decide qué ve en la parte de reseñas
            HttpSession session = request.getSession(false);
            Cliente cliente = (session == null) ? null
                    : (Cliente) session.getAttribute(LoginServlet.CLIENTE_SESION);

            boolean puedeResenar = false;
            boolean tieneEstadia = false;

            if (cliente != null) {
                puedeResenar = resenaDAO.puedeResenar(cliente.getId(), id);
                tieneEstadia = puedeResenar || resenaDAO.tieneEstadiaTerminada(cliente.getId(), id);
            }

            request.setAttribute("logueado", cliente != null);
            request.setAttribute("puedeResenar", puedeResenar);
            request.setAttribute("tieneEstadia", tieneEstadia);

            // ===== Temporadas: la de hoy fija el precio que se muestra =====
            List<PeriodoTemporada> temporadas = temporadaDAO.listar();
            LocalDate hoy = LocalDate.now();
            request.setAttribute("temporadaActual", PeriodoTemporada.buscar(temporadas, id, hoy));
            // El recuadro BAJA / MEDIA / ALTA solo aparece si hay períodos vigentes o futuros
            request.setAttribute("hayTemporadas", temporadas.stream()
                    .anyMatch(p -> p.aplicaA(id) && !p.getHasta().isBefore(hoy)));
            request.setAttribute("tiposTemporada", TipoTemporada.values());

            request.setAttribute("colchonPorNoche", CalculoPrecio.COLCHON_POR_NOCHE);

            // ===== Hasta qué fecha se puede reservar =====
            LocalDate ultimaFecha = Reserva.ultimaFechaReservable(hoy);
            request.setAttribute("diasAnticipacion", Reserva.DIAS_ANTICIPACION_MAXIMA);
            request.setAttribute("nochesMinimas", Reserva.NOCHES_MINIMAS);
            request.setAttribute("nochesMinimasEneroFebrero", Reserva.NOCHES_MINIMAS_ENERO_FEBRERO);
            // Una para el calendario (2027-02-26) y otra para leer (26/02/2027)
            request.setAttribute("ultimaFechaReservable", ultimaFecha.toString());
            request.setAttribute("ultimaFechaReservableTexto",
                    ultimaFecha.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));

            // Enviar los datos al JSP
            request.setAttribute("alojamiento", alojamiento);
            request.setAttribute("servicios", servicios);

            Seo.alojamiento(request, alojamiento);

            request.getRequestDispatcher("/WEB-INF/views/alojamiento-detalle.jsp")
                    .forward(request, response);

        } catch (SQLException e) {

            throw new ServletException(
                    "Error al buscar el alojamiento y sus servicios",
                    e
            );
        }
    }
}