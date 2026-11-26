package com.filey.persistencia;

import com.filey.datos.Editorial;
import com.filey.excepciones.PersistenciaException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EditorialDAOImpl implements IEditorialDAO {

    @Override
    public boolean insertar(Editorial editorial) throws PersistenciaException {
        String sql = "INSERT INTO editoriales (id, nombre, email_contacto) VALUES (?, ?, ?)";
        try (PreparedStatement ps = ConexionDB.getConexion().prepareStatement(sql)) {
            ps.setString(1, editorial.getId());
            ps.setString(2, editorial.getNombre());
            ps.setString(3, editorial.getEmailContacto());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al insertar editorial " + editorial.getNombre(), "Editorial", "CREATE", e);
        }
    }

    @Override
    public List<Editorial> listarTodas() throws PersistenciaException {
        List<Editorial> lista = new ArrayList<>();
        String sql = "SELECT id, nombre, email_contacto FROM editoriales";
        try (PreparedStatement ps = ConexionDB.getConexion().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Editorial(
                    rs.getString("id"),
                    rs.getString("nombre"),
                    rs.getString("email_contacto")
                ));
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al leer listado de editoriales", "Editorial", "READ", e);
        }
    }

    @Override
    public Editorial buscarPorId(String id) throws PersistenciaException {
        String sql = "SELECT id, nombre, email_contacto FROM editoriales WHERE id = ?";
        try (PreparedStatement ps = ConexionDB.getConexion().prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Editorial(
                        rs.getString("id"),
                        rs.getString("nombre"),
                        rs.getString("email_contacto")
                    );
                }
            }
            return null;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar editorial ID: " + id, "Editorial", "READ", e);
        }
    }

    @Override
    public boolean actualizar(Editorial editorial) throws PersistenciaException {
        String sql = "UPDATE editoriales SET nombre = ?, email_contacto = ? WHERE id = ?";
        try (PreparedStatement ps = ConexionDB.getConexion().prepareStatement(sql)) {
            ps.setString(1, editorial.getNombre());
            ps.setString(2, editorial.getEmailContacto());
            ps.setString(3, editorial.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al actualizar editorial " + editorial.getId(), "Editorial", "UPDATE", e);
        }
    }

    @Override
    public boolean eliminar(String id) throws PersistenciaException {
        String sql = "DELETE FROM editoriales WHERE id = ?";
        try (PreparedStatement ps = ConexionDB.getConexion().prepareStatement(sql)) {
            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenciaException("No se puede eliminar editorial " + id + " (tiene reservaciones)", "Editorial", "DELETE", e);
        }
    }
}