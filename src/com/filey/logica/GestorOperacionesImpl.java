package com.filey.logica;

import com.filey.datos.*;
import com.filey.excepciones.OperacionStandException;
import com.filey.excepciones.PersistenciaException;
import com.filey.persistencia.*;
import java.time.LocalDateTime;

public class GestorOperacionesImpl implements IGestorOperaciones {
    private static final double PORCENTAJE_PARA_OCUPADO = 0.15;

    private final IStandDAO standDAO;
    private final IEditorialDAO editorialDAO;
    private final IReservacionDAO reservacionDAO;

    public GestorOperacionesImpl(IStandDAO standDAO, IEditorialDAO editorialDAO, IReservacionDAO reservacionDAO) {
        this.standDAO = standDAO;
        this.editorialDAO = editorialDAO;
        this.reservacionDAO = reservacionDAO;
    }

    @Override
    public double calcularCostoTotal(Stand stand) {
        return stand.getMetrosCuadrados() * stand.getValorMetroCuadrado();
    }

    @Override
    public boolean reservarStand(Stand stand, Editorial editorial) throws PersistenciaException, OperacionStandException {
        if (stand.getEstado() != EstadoStand.DISPONIBLE) {
            throw new OperacionStandException("El stand no está disponible (Estado: " + stand.getEstado() + ")", stand.getId());
        }
        editorialDAO.insertar(editorial);
        Reservacion nuevaReserva = new Reservacion(
            0, stand, editorial, 0.0,
            LocalDateTime.now().plusHours(12),
            LocalDateTime.now().plusDays(1),
            LocalDateTime.now().plusDays(5),
            true
        );
        return reservacionDAO.registrarReservacion(nuevaReserva);
    }

    @Override
    public boolean registrarPago(Reservacion reservacion, double montoPago) throws PersistenciaException, OperacionStandException {
        if (montoPago <= 0) {
            throw new OperacionStandException("El monto de pago debe ser mayor a cero.", reservacion.getStand().getId());
        }
        double montoActualizado = reservacion.getMontoPagado() + montoPago;
        reservacionDAO.actualizarPago(reservacion.getIdReservacion(), montoActualizado);
        reservacion.setMontoPagado(montoActualizado);

        Stand stand = reservacion.getStand();
        double porcentajePagado = montoActualizado / calcularCostoTotal(stand);

        if (stand.getEstado() == EstadoStand.RESERVADO && porcentajePagado >= PORCENTAJE_PARA_OCUPADO) {
            standDAO.actualizarEstado(stand.getId(), EstadoStand.OCUPADO);
            stand.setEstado(EstadoStand.OCUPADO);
        }
        return true;
    }

    @Override
    public boolean asignarReservaEspecial(Stand stand, Editorial editorial) throws PersistenciaException, OperacionStandException {
        if (stand.getEstado() != EstadoStand.BLOQUEADO) {
            throw new OperacionStandException("Solo se puede asignar reserva especial a stands BLOQUEADOS.", stand.getId());
        }
        editorialDAO.insertar(editorial);
        Reservacion especial = new Reservacion(
            0, stand, editorial, 0.0,
            LocalDateTime.now().plusHours(24),
            LocalDateTime.now().plusDays(2),
            LocalDateTime.now().plusDays(7),
            true
        );
        return reservacionDAO.registrarReservacion(especial);
    }

    @Override
    public boolean liberarStandBloqueado(Stand stand) throws PersistenciaException, OperacionStandException {
        if (stand.getEstado() != EstadoStand.BLOQUEADO) {
            throw new OperacionStandException("El stand no se encuentra en estado BLOQUEADO.", stand.getId());
        }
        if (standDAO.actualizarEstado(stand.getId(), EstadoStand.DISPONIBLE)) {
            stand.setEstado(EstadoStand.DISPONIBLE);
            return true;
        }
        return false;
    }
}