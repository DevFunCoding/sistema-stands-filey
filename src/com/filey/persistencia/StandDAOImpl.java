package com.filey.persistencia;

import com.filey.datos.EstadoStand;
import com.filey.datos.Stand;
import com.filey.excepciones.PersistenciaException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StandDAOImpl implements IStandDAO {

    @Override
    public boolean insertar(Stand stand) throws PersistenciaException {
        String sql = "INSERT INTO stands (id, metros_cuadrados, valor_metro_cuadrado, estado) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = ConexionDB.getConexion().prepareStatement(sql)) {
            ps.setString(1, stand.getId());
            ps.setDouble(2, stand.getMetrosCuadrados());
            ps.setDouble(3, stand.getValorMetroCuadrado());
            ps.setString(4, stand.getEstado().name());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al insertar stand " + stand.getId(), "Stand", "CREATE", e);
        }
    }

    @Override
    public List<Stand> listarTodos() throws PersistenciaException {
        List<Stand> lista = new ArrayList<>();
        String sql = "SELECT id, metros_cuadrados, valor_metro_cuadrado, estado FROM stands";
        try (PreparedStatement ps = ConexionDB.getConexion().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Stand(
                    rs.getString("id"),
                    rs.getDouble("metros_cuadrados"),
                    rs.getDouble("valor_metro_cuadrado"),
                    EstadoStand.valueOf(rs.getString("estado"))
                ));
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al leer listado de stands", "Stand", "READ", e);
        }
    }

    @Override
    public Stand buscarPorId(String id) throws PersistenciaException {
        String sql = "SELECT id, metros_cuadrados, valor_metro_cuadrado, estado FROM stands WHERE id = ?";
        try (PreparedStatement ps = ConexionDB.getConexion().prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Stand(
                        rs.getString("id"),
                        rs.getDouble("metros_cuadrados"),
                        rs.getDouble("valor_metro_cuadrado"),
                        EstadoStand.valueOf(rs.getString("estado"))
                    );
                }
            }
            return null;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar stand ID: " + id, "Stand", "READ", e);
        }
    }

    @Override
    public boolean actualizarEstado(String idStand, EstadoStand nuevoEstado) throws PersistenciaException {
        String sql = "UPDATE stands SET estado = ? WHERE id = ?";
        try (PreparedStatement ps = ConexionDB.getConexion().prepareStatement(sql)) {
            ps.setString(1, nuevoEstado.name());
            ps.setString(2, idStand);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al actualizar estado del stand " + idStand, "Stand", "UPDATE", e);
        }
    }

    @Override
    public boolean eliminar(String idStand) throws PersistenciaException {
        String sql = "DELETE FROM stands WHERE id = ?";
        try (PreparedStatement ps = ConexionDB.getConexion().prepareStatement(sql)) {
            ps.setString(1, idStand);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenciaException("No se puede eliminar stand " + idStand + " (posibles reservas asociadas)", "Stand", "DELETE", e);
        }
    }
}