package com.filey.persistencia;

import com.filey.datos.*;
import com.filey.excepciones.PersistenciaException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PagoDAOImpl implements IPagoDAO {

    private static final String BASE_SELECT =
        "SELECT p.id_pago, p.monto, p.fecha_pago, " +
        "r.id_reservacion, r.monto_pagado, r.limite_reserva, r.limite_pronto_pago, r.limite_pago_total, r.activa, " +
        "s.id AS id_stand, s.metros_cuadrados, s.valor_metro_cuadrado, s.estado, " +
        "e.id AS id_editorial, e.nombre AS nombre_editorial, e.email_contacto " +
        "FROM pagos p " +
        "JOIN reservaciones r ON p.id_reservacion = r.id_reservacion " +
        "JOIN stands s ON r.id_stand = s.id " +
        "JOIN editoriales e ON r.id_editorial = e.id ";

    @Override
    public boolean registrarPago(Pago pago) throws PersistenciaException {
        String sqlInsert = "INSERT INTO pagos (id_reservacion, monto, fecha_pago) VALUES (?, ?, ?)";
        String sqlUpdateReserva = "UPDATE reservaciones SET monto_pagado = monto_pagado + ? WHERE id_reservacion = ?";
        Connection conn = null;

        try {
            conn = ConexionDB.getConexion();
            conn.setAutoCommit(false);

            try (PreparedStatement psInsert = conn.prepareStatement(sqlInsert, Statement.RETURN_GENERATED_KEYS)) {
                psInsert.setInt(1, pago.getReservacion().getIdReservacion());
                psInsert.setDouble(2, pago.getMonto());
                psInsert.setTimestamp(3, Timestamp.valueOf(pago.getFechaPago()));
                psInsert.executeUpdate();

                try (ResultSet keys = psInsert.getGeneratedKeys()) {
                    if (keys.next()) pago.setIdPago(keys.getInt(1));
                }
            }

            try (PreparedStatement psUpdate = conn.prepareStatement(sqlUpdateReserva)) {
                psUpdate.setDouble(1, pago.getMonto());
                psUpdate.setInt(2, pago.getReservacion().getIdReservacion());
                psUpdate.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            throw new PersistenciaException("Error transaccional al registrar abono en reservación #" + pago.getReservacion().getIdReservacion(), "Pago", "CREATE", e);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
            }
        }
    }

    @Override
    public List<Pago> listarTodos() throws PersistenciaException {
        List<Pago> lista = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY p.fecha_pago DESC";
        try (PreparedStatement ps = ConexionDB.getConexion().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapearPago(rs));
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al listar todos los pagos", "Pago", "READ", e);
        }
    }

    @Override
    public List<Pago> listarPorMes(int anio, int mes) throws PersistenciaException {
        List<Pago> lista = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE YEAR(p.fecha_pago) = ? AND MONTH(p.fecha_pago) = ? ORDER BY p.fecha_pago ASC";
        try (PreparedStatement ps = ConexionDB.getConexion().prepareStatement(sql)) {
            ps.setInt(1, anio);
            ps.setInt(2, mes);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapearPago(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al consultar pagos del mes " + mes + "/" + anio, "Pago", "READ", e);
        }
    }

    @Override
    public List<Pago> listarPorEditorial(String idEditorial) throws PersistenciaException {
        List<Pago> lista = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE e.id = ? ORDER BY p.fecha_pago ASC";
        try (PreparedStatement ps = ConexionDB.getConexion().prepareStatement(sql)) {
            ps.setString(1, idEditorial);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapearPago(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al consultar pagos de la editorial " + idEditorial, "Pago", "READ", e);
        }
    }

    @Override
    public List<Pago> listarPorReservacion(int idReservacion) throws PersistenciaException {
        List<Pago> lista = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE r.id_reservacion = ? ORDER BY p.fecha_pago ASC";
        try (PreparedStatement ps = ConexionDB.getConexion().prepareStatement(sql)) {
            ps.setInt(1, idReservacion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapearPago(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al consultar pagos de la reservación #" + idReservacion, "Pago", "READ", e);
        }
    }

    @Override
    public boolean actualizarMonto(int idPago, double nuevoMonto) throws PersistenciaException {
        String sqlSelect = "SELECT id_reservacion, monto FROM pagos WHERE id_pago = ?";
        String sqlUpdatePago = "UPDATE pagos SET monto = ? WHERE id_pago = ?";
        String sqlSyncReserva = "UPDATE reservaciones SET monto_pagado = monto_pagado + ? WHERE id_reservacion = ?";
        Connection conn = null;

        try {
            conn = ConexionDB.getConexion();
            conn.setAutoCommit(false);

            int idReservacion;
            double montoAnterior;
            try (PreparedStatement psSel = conn.prepareStatement(sqlSelect)) {
                psSel.setInt(1, idPago);
                try (ResultSet rs = psSel.executeQuery()) {
                    if (!rs.next()) return false;
                    idReservacion = rs.getInt("id_reservacion");
                    montoAnterior = rs.getDouble("monto");
                }
            }

            try (PreparedStatement psUpd = conn.prepareStatement(sqlUpdatePago)) {
                psUpd.setDouble(1, nuevoMonto);
                psUpd.setInt(2, idPago);
                psUpd.executeUpdate();
            }

            double diferencia = nuevoMonto - montoAnterior;
            try (PreparedStatement psSync = conn.prepareStatement(sqlSyncReserva)) {
                psSync.setDouble(1, diferencia);
                psSync.setInt(2, idReservacion);
                psSync.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            throw new PersistenciaException("Error al actualizar monto del pago #" + idPago, "Pago", "UPDATE", e);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
            }
        }
    }

    @Override
    public boolean eliminar(int idPago) throws PersistenciaException {
        String sqlSelect = "SELECT id_reservacion, monto FROM pagos WHERE id_pago = ?";
        String sqlDelete = "DELETE FROM pagos WHERE id_pago = ?";
        String sqlSyncReserva = "UPDATE reservaciones SET monto_pagado = GREATEST(0, monto_pagado - ?) WHERE id_reservacion = ?";
        Connection conn = null;

        try {
            conn = ConexionDB.getConexion();
            conn.setAutoCommit(false);

            int idReservacion;
            double monto;
            try (PreparedStatement psSel = conn.prepareStatement(sqlSelect)) {
                psSel.setInt(1, idPago);
                try (ResultSet rs = psSel.executeQuery()) {
                    if (!rs.next()) return false;
                    idReservacion = rs.getInt("id_reservacion");
                    monto = rs.getDouble("monto");
                }
            }

            try (PreparedStatement psDel = conn.prepareStatement(sqlDelete)) {
                psDel.setInt(1, idPago);
                psDel.executeUpdate();
            }

            try (PreparedStatement psSync = conn.prepareStatement(sqlSyncReserva)) {
                psSync.setDouble(1, monto);
                psSync.setInt(2, idReservacion);
                psSync.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            throw new PersistenciaException("Error al eliminar pago #" + idPago, "Pago", "DELETE", e);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
            }
        }
    }

    private Pago mapearPago(ResultSet rs) throws SQLException {
        Stand stand = new Stand(
            rs.getString("id_stand"),
            rs.getDouble("metros_cuadrados"),
            rs.getDouble("valor_metro_cuadrado"),
            EstadoStand.valueOf(rs.getString("estado"))
        );
        Editorial editorial = new Editorial(
            rs.getString("id_editorial"),
            rs.getString("nombre_editorial"),
            rs.getString("email_contacto")
        );
        Timestamp tRes = rs.getTimestamp("limite_reserva");
        Timestamp tPronto = rs.getTimestamp("limite_pronto_pago");
        Timestamp tTotal = rs.getTimestamp("limite_pago_total");

        Reservacion reservacion = new Reservacion(
            rs.getInt("id_reservacion"),
            stand,
            editorial,
            rs.getDouble("monto_pagado"),
            tRes != null ? tRes.toLocalDateTime() : null,
            tPronto != null ? tPronto.toLocalDateTime() : null,
            tTotal != null ? tTotal.toLocalDateTime() : null,
            rs.getBoolean("activa")
        );

        return new Pago(
            rs.getInt("id_pago"),
            reservacion,
            rs.getDouble("monto"),
            rs.getTimestamp("fecha_pago").toLocalDateTime()
        );
    }
}