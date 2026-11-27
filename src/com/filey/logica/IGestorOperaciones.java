package com.filey.logica;

import com.filey.datos.Editorial;
import com.filey.datos.Pago;
import com.filey.datos.Reservacion;
import com.filey.datos.Stand;
import com.filey.excepciones.OperacionStandException;
import com.filey.excepciones.PersistenciaException;
import java.util.List;

public interface IGestorOperaciones {
    double calcularCostoTotal(Stand stand);
    double calcularSaldoPendiente(Reservacion reservacion);
    boolean reservarStand(Stand stand, Editorial editorial) throws PersistenciaException, OperacionStandException;
    Pago registrarPago(Reservacion reservacion, double montoPago) throws PersistenciaException, OperacionStandException;
    List<Pago> consultarPagosPorMes(int anio, int mes) throws PersistenciaException, OperacionStandException;
    List<Pago> consultarPagosPorEditorial(String idEditorial) throws PersistenciaException;
    boolean asignarReservaEspecial(Stand stand, Editorial editorial) throws PersistenciaException, OperacionStandException;
    boolean liberarStandBloqueado(Stand stand) throws PersistenciaException, OperacionStandException;
}