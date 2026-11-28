package org.example;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Períodos de temporada (tabla "temporada"). */
public class TemporadaDAO {

    private static final String SELECT = """
            SELECT t.id, t.tipo, t.alojamiento_id, a.nombre AS alojamiento, t.desde, t.hasta, t.precio, t.nota
            FROM temporada t
            LEFT JOIN alojamiento a ON a.id = t.alojamiento_id
            """;

    /** Todos los períodos, del que empieza antes al que empieza después. */
    public List<PeriodoTemporada> listar() throws SQLException {
        try (Connection conexion = ConexionBD.obtenerConexion()) {
            return listar(conexion);
        }
    }

    /** Igual que listar(), aprovechando una conexión ya abierta (la usa ReservaDao para los precios). */
    static List<PeriodoTemporada> listar(Connection conexion) throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(SELECT + " ORDER BY t.desde, t.id");
             ResultSet fila = sentencia.executeQuery()) {
            List<PeriodoTemporada> periodos = new ArrayList<>();
            while (fila.next()) {
                periodos.add(mapear(fila));
            }
            return periodos;
        }
    }

    /**
     * Guarda una temporada con un precio por casa: reemplaza los períodos "originales" (vacío si es nueva)
     * por uno para cada casa que tiene precio. Todo ocurre en una transacción: si alguna casa ya tiene
     * otro período en esas fechas no se guarda nada.
     * Lanza IllegalArgumentException con un mensaje para mostrar si no se puede.
     *
     * @param precios id del alojamiento → precio por noche
     */
    public void guardarGrupo(List<Integer> originales, TipoTemporada tipo, LocalDate desde, LocalDate hasta,
                             String nota, Map<Integer, BigDecimal> precios) throws SQLException {
        try (Connection conexion = ConexionBD.obtenerConexion()) {
            conexion.setAutoCommit(false);
            try {
                if (borrar(conexion, originales) != originales.size()) {
                    throw new IllegalArgumentException(
                            "Esos períodos cambiaron mientras los editabas. Volvé a abrirlos desde la lista.");
                }

                List<String> cruces = GrupoTemporada.superposiciones(listar(conexion), precios.keySet(), desde, hasta);
                if (!cruces.isEmpty()) {
                    String detalle = String.join("; ", cruces.subList(0, Math.min(3, cruces.size())));
                    throw new IllegalArgumentException("No se guardó nada. Ya hay períodos en esas fechas: " + detalle
                            + (cruces.size() > 3 ? " y " + (cruces.size() - 3) + " más." : "."));
                }

                try (PreparedStatement sentencia = conexion.prepareStatement(
                        "INSERT INTO temporada (tipo, alojamiento_id, desde, hasta, precio, nota) VALUES (?, ?, ?, ?, ?, ?)")) {
                    for (Map.Entry<Integer, BigDecimal> casa : precios.entrySet()) {
                        sentencia.setString(1, tipo.name());
                        sentencia.setInt(2, casa.getKey());
                        sentencia.setDate(3, Date.valueOf(desde));
                        sentencia.setDate(4, Date.valueOf(hasta));
                        sentencia.setBigDecimal(5, casa.getValue());
                        sentencia.setString(6, nota);
                        sentencia.addBatch();
                    }
                    sentencia.executeBatch();
                }
                conexion.commit();
            } catch (SQLException | RuntimeException e) {
                conexion.rollback();
                throw e;
            }
        }
    }

    /** Elimina esos períodos. Devuelve cuántos borró. */
    public int eliminar(List<Integer> ids) throws SQLException {
        try (Connection conexion = ConexionBD.obtenerConexion()) {
            return borrar(conexion, ids);
        }
    }

    private static int borrar(Connection conexion, List<Integer> ids) throws SQLException {
        int borrados = 0;
        try (PreparedStatement sentencia = conexion.prepareStatement("DELETE FROM temporada WHERE id = ?")) {
            for (int id : ids) {
                sentencia.setInt(1, id);
                borrados += sentencia.executeUpdate();
            }
        }
        return borrados;
    }

    private static PeriodoTemporada mapear(ResultSet fila) throws SQLException {
        int alojamientoId = fila.getInt("alojamiento_id");
        boolean paraTodos = fila.wasNull();
        return new PeriodoTemporada(
                fila.getInt("id"),
                TipoTemporada.valueOf(fila.getString("tipo")),
                paraTodos ? null : alojamientoId,
                fila.getString("alojamiento"),
                fila.getDate("desde").toLocalDate(),
                fila.getDate("hasta").toLocalDate(),
                fila.getBigDecimal("precio"),
                fila.getString("nota"));
    }
}
