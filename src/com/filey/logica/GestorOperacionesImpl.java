package com.filey.logica;

import com.filey.datos.*;
import com.filey.excepciones.OperacionStandException;
import com.filey.excepciones.PersistenciaException;
import com.filey.persistencia.*;
import java.time.LocalDateTime;
import java.util.List;

public class GestorOperacionesImpl implements IGestorOperaciones {
    private static final double PORCENTAJE_PARA_OCUPADO = 0.15;

    private final IStandDAO standDAO;
    private final IEditorialDAO editorialDAO;
    private final IReservacionDAO reservacionDAO;
    private final IPagoDAO pagoDAO;

    public GestorOperacionesImpl(IStandDAO standDAO, IEditorialDAO editorialDAO,
                                 IReservacionDAO reservacionDAO, IPagoDAO pagoDAO) {
        this.standDAO = standDAO;
        this.editorialDAO = editorialDAO;
        this.reservacionDAO = reservacionDAO;
        this.pagoDAO = pagoDAO;
    }

    @Override
    public double calcularCostoTotal(Stand stand) {
        return stand.getMetrosCuadrados() * stand.getValorMetroCuadrado();
    }

    @Override
    public double calcularSaldoPendiente(Reservacion reservacion) {
        double total = calcularCostoTotal(reservacion.getStand());
        return Math.max(0.0, total - reservacion.getMontoPagado());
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
    public Pago registrarPago(Reservacion reservacion, double montoPago) throws PersistenciaException, OperacionStandException {
        Stand stand = reservacion.getStand();
        if (montoPago <= 0) {
            throw new OperacionStandException("El monto del abono debe ser mayor a cero.", stand.getId());
        }
        if (reservacion.getLimitePagoTotal() != null && LocalDateTime.now().isAfter(reservacion.getLimitePagoTotal())) {
            throw new OperacionStandException("La fecha límite de pago total ha vencido (" + reservacion.getLimitePagoTotal().toLocalDate() + ").", stand.getId());
        }
        double saldoPendiente = calcularSaldoPendiente(reservacion);
        if (montoPago > saldoPendiente) {
            throw new OperacionStandException(
                String.format("El abono ($%.2f) excede el saldo pendiente ($%.2f).", montoPago, saldoPendiente),
                stand.getId()
            );
        }

        Pago nuevoPago = new Pago(0, reservacion, montoPago, LocalDateTime.now());
        pagoDAO.registrarPago(nuevoPago);

        double montoActualizado = reservacion.getMontoPagado() + montoPago;
        reservacion.setMontoPagado(montoActualizado);

        double porcentajePagado = montoActualizado / calcularCostoTotal(stand);
        if (stand.getEstado() == EstadoStand.RESERVADO && porcentajePagado >= PORCENTAJE_PARA_OCUPADO) {
            standDAO.actualizarEstado(stand.getId(), EstadoStand.OCUPADO);
            stand.setEstado(EstadoStand.OCUPADO);
        }
        return nuevoPago;
    }

    @Override
    public List<Pago> consultarPagosPorMes(int anio, int mes) throws PersistenciaException, OperacionStandException {
        if (mes < 1 || mes > 12) {
            throw new OperacionStandException("El mes debe estar entre 1 y 12.", "CONSULTA-MES");
        }
        return pagoDAO.listarPorMes(anio, mes);
    }

    @Override
    public List<Pago> consultarPagosPorEditorial(String idEditorial) throws PersistenciaException {
        return pagoDAO.listarPorEditorial(idEditorial);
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