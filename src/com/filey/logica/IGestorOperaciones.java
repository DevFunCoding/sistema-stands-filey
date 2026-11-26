package com.filey.logica;

import com.filey.datos.Editorial;
import com.filey.datos.Reservacion;
import com.filey.datos.Stand;
import com.filey.excepciones.OperacionStandException;
import com.filey.excepciones.PersistenciaException;

public interface IGestorOperaciones {
    double calcularCostoTotal(Stand stand);
    boolean reservarStand(Stand stand, Editorial editorial) throws PersistenciaException, OperacionStandException;
    boolean registrarPago(Reservacion reservacion, double montoPago) throws PersistenciaException, OperacionStandException;
    boolean asignarReservaEspecial(Stand stand, Editorial editorial) throws PersistenciaException, OperacionStandException;
    boolean liberarStandBloqueado(Stand stand) throws PersistenciaException, OperacionStandException;
}