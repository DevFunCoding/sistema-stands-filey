package com.filey.datos;

import java.time.LocalDateTime;

public class Pago {
    private int idPago;
    private Reservacion reservacion;
    private double monto;
    private LocalDateTime fechaPago;

    public Pago(int idPago, Reservacion reservacion, double monto, LocalDateTime fechaPago) {
        this.idPago = idPago;
        this.reservacion = reservacion;
        this.monto = monto;
        this.fechaPago = fechaPago;
    }

    public int getIdPago() { return idPago; }
    public void setIdPago(int idPago) { this.idPago = idPago; }
    public Reservacion getReservacion() { return reservacion; }
    public double getMonto() { return monto; }
    public void setMonto(double monto) { this.monto = monto; }
    public LocalDateTime getFechaPago() { return fechaPago; }
    public void setFechaPago(LocalDateTime fechaPago) { this.fechaPago = fechaPago; }
}