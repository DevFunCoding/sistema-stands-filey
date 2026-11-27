package com.filey.persistencia;

import com.filey.datos.Pago;
import com.filey.excepciones.PersistenciaException;
import java.util.List;

public interface IPagoDAO {
    boolean registrarPago(Pago pago) throws PersistenciaException;
    List<Pago> listarTodos() throws PersistenciaException;
    List<Pago> listarPorMes(int anio, int mes) throws PersistenciaException;
    List<Pago> listarPorEditorial(String idEditorial) throws PersistenciaException;
    List<Pago> listarPorReservacion(int idReservacion) throws PersistenciaException;
    boolean actualizarMonto(int idPago, double nuevoMonto) throws PersistenciaException;
    boolean eliminar(int idPago) throws PersistenciaException;
}