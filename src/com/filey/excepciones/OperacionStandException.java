package com.filey.excepciones;

public class OperacionStandException extends Exception {
    private final String idStand;

    public OperacionStandException(String mensaje, String idStand) {
        super(mensaje);
        this.idStand = idStand;
    }

    public String getIdStand() { return idStand; }
}