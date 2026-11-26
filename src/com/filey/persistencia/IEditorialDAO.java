package com.filey.persistencia;

import com.filey.datos.Editorial;
import com.filey.excepciones.PersistenciaException;
import java.util.List;

public interface IEditorialDAO {
    boolean insertar(Editorial editorial) throws PersistenciaException;
    List<Editorial> listarTodas() throws PersistenciaException;
    Editorial buscarPorId(String id) throws PersistenciaException;
    boolean actualizar(Editorial editorial) throws PersistenciaException;
    boolean eliminar(String id) throws PersistenciaException;
}