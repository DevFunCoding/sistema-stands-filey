package com.filey.excepciones;

public class PersistenciaException extends Exception {
    private final String entidadAfectada;
    private final String operacionCRUD;

    public PersistenciaException(String mensaje, String entidadAfectada, String operacionCRUD, Throwable causa) {
        super(mensaje, causa);
        this.entidadAfectada = entidadAfectada;
        this.operacionCRUD = operacionCRUD;
    }

    public String getEntidadAfectada() { return entidadAfectada; }
    public String getOperacionCRUD() { return operacionCRUD; }
}