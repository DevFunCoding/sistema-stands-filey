package com.filey.persistencia;

import com.filey.datos.Reservacion;
import com.filey.excepciones.PersistenciaException;
import java.util.List;

public interface IReservacionDAO {
    boolean registrarReservacion(Reservacion reservacion) throws PersistenciaException;
    Reservacion buscarActivaPorStand(String idStand) throws PersistenciaException;
    List<Reservacion> listarActivas() throws PersistenciaException;
    boolean actualizarPago(int idReservacion, double nuevoMonto) throws PersistenciaException;
    boolean cancelarReservacion(int idReservacion, String idStand) throws PersistenciaException;
}