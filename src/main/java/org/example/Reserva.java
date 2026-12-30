package org.example;

import java.sql.Date;
import java.time.LocalDate;

public class Reserva {

    // Los clientes solo pueden reservar dentro de este plazo: más adelante puede no haber precios definidos
    public static final int DIAS_ANTICIPACION_MAXIMA = 90;

    // Estadía mínima que puede pedir un cliente. En enero y febrero (temporada alta) es más larga.
    public static final int NOCHES_MINIMAS = 2;
    public static final int NOCHES_MINIMAS_ENERO_FEBRERO = 3;

    /**
     * Noches mínimas de una estadía: 3 si alguna de sus noches cae en enero o febrero, 2 en los demás casos.
     * Una estadía menor se puede consultar por WhatsApp.
     */
    public static int nochesMinimas(LocalDate ingreso, LocalDate salida) {
        for (LocalDate noche = ingreso; noche.isBefore(salida); noche = noche.plusDays(1)) {
            int mes = noche.getMonthValue();
            if (mes == 1 || mes == 2) {
                return NOCHES_MINIMAS_ENERO_FEBRERO;
            }
        }
        return NOCHES_MINIMAS;
    }

    /** Último día que puede abarcar (salida incluida) una reserva que un cliente pide hoy. */
    public static LocalDate ultimaFechaReservable(LocalDate hoy) {
        return hoy.plusDays(DIAS_ANTICIPACION_MAXIMA);
    }

    private int id;
    private Date fechaIngreso;
    private Date fechaSalida;
    private int cantidadHuespedes;
    private EstadoReserva estado;
    private Date fechaSolicitud;
    private int alojamientoId;
    private String nombreAlojamiento;
    // Cuenta del precio, noche por noche según las temporadas (null si la consulta no la trae)
    private CalculoPrecio calculo;
    // Precio total que fijó el administrador (null = se usa el calculado)
    private java.math.BigDecimal precioAcordado;
    private boolean medioDiaExtra;
    private boolean correoRecordatorioEnviado;
    private boolean correoResenaEnviado;
    private boolean colchonExtra;

    public Reserva(int id, Date fechaIngreso, Date fechaSalida, int cantidadHuespedes,
                   EstadoReserva estado, Date fechaSolicitud, int alojamientoId) {
        this.id = id;
        this.fechaIngreso = fechaIngreso;
        this.fechaSalida = fechaSalida;
        this.cantidadHuespedes = cantidadHuespedes;
        this.estado = estado;
        this.fechaSolicitud = fechaSolicitud;
        this.alojamientoId = alojamientoId;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Date getFechaIngreso() {
        return fechaIngreso;
    }

    public void setFechaIngreso(Date fechaIngreso) {
        this.fechaIngreso = fechaIngreso;
    }

    public Date getFechaSalida() {
        return fechaSalida;
    }

    public void setFechaSalida(Date fechaSalida) {
        this.fechaSalida = fechaSalida;
    }

    public int getCantidadHuespedes() {
        return cantidadHuespedes;
    }

    public void setCantidadHuespedes(int cantidadHuespedes) {
        this.cantidadHuespedes = cantidadHuespedes;
    }

    public EstadoReserva getEstado() {
        return estado;
    }

    public void setEstado(EstadoReserva estado) {
        this.estado = estado;
    }

    public Date getFechaSolicitud() {
        return fechaSolicitud;
    }

    public void setFechaSolicitud(Date fechaSolicitud) {
        this.fechaSolicitud = fechaSolicitud;
    }

    public int getAlojamientoId() {
        return alojamientoId;
    }

    public void setAlojamientoId(int alojamientoId) {
        this.alojamientoId = alojamientoId;
    }

    @Override
    public String toString() {
        return "Reserva{id=" + id + ", ingreso=" + fechaIngreso + ", salida=" + fechaSalida +
                ", huespedes=" + cantidadHuespedes + ", estado=" + estado +
                ", solicitado=" + fechaSolicitud + ", alojamientoId=" + alojamientoId + "}";
    }

    public String getNombreAlojamiento() {
        return nombreAlojamiento;
    }

    public void setNombreAlojamiento(String nombreAlojamiento) {
        this.nombreAlojamiento = nombreAlojamiento;
    }

    public java.math.BigDecimal getPrecioAcordado() {
        return precioAcordado;
    }

    public void setPrecioAcordado(java.math.BigDecimal precioAcordado) {
        this.precioAcordado = precioAcordado;
    }

    public CalculoPrecio getCalculo() {
        return calculo;
    }

    public void setCalculo(CalculoPrecio calculo) {
        this.calculo = calculo;
    }

    /** Lo que se cobra por la reserva: el precio acordado si hay uno; si no, el calculado. */
    public double getPrecioTotal() {
        if (precioAcordado != null) {
            return precioAcordado.doubleValue();
        }
        return calculo == null ? 0 : calculo.getTotal();
    }

    public boolean isMedioDiaExtra() {
        return medioDiaExtra;
    }

    public void setMedioDiaExtra(boolean medioDiaExtra) {
        this.medioDiaExtra = medioDiaExtra;
    }

    public boolean isCorreoRecordatorioEnviado() {return correoRecordatorioEnviado;}

    public void setCorreoRecordatorioEnviado(boolean correoRecordatorioEnviado) {this.correoRecordatorioEnviado = correoRecordatorioEnviado;}

    public boolean isCorreoResenaEnviado() {return correoResenaEnviado;}

    public void setCorreoResenaEnviado(boolean correoResenaEnviado) {this.correoResenaEnviado = correoResenaEnviado;}

    public boolean isColchonExtra() {return colchonExtra;}

    public void setColchonExtra(boolean colchonExtra) {this.colchonExtra = colchonExtra;}

}

