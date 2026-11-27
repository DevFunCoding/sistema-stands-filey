package com.filey.persistencia;

import com.filey.datos.EstadoStand;
import com.filey.datos.Stand;
import com.filey.excepciones.PersistenciaException;
import java.util.List;

public interface IStandDAO {
    boolean insertar(Stand stand) throws PersistenciaException;
    List<Stand> listarTodos() throws PersistenciaException;
    Stand buscarPorId(String id) throws PersistenciaException;
    boolean actualizarEstado(String idStand, EstadoStand nuevoEstado) throws PersistenciaException;
    boolean eliminar(String idStand) throws PersistenciaException;
}