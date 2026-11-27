package com.filey.controlador;

import com.filey.datos.*;
import com.filey.excepciones.OperacionStandException;
import com.filey.excepciones.PersistenciaException;
import com.filey.logica.IGestorOperaciones;
import com.filey.notificaciones.IObservadorAlerta;
import com.filey.notificaciones.MotorNotificaciones;
import com.filey.persistencia.*;
import com.filey.vista.FileyView;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class FileyController {
    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final FileyView view;
    private final IGestorOperaciones gestor;
    private final IStandDAO standDAO;
    private final IEditorialDAO editorialDAO;
    private final IReservacionDAO reservacionDAO;
    private final IPagoDAO pagoDAO;
    private final MotorNotificaciones motorNotificaciones;

    public FileyController(FileyView view, IGestorOperaciones gestor,
                           IStandDAO standDAO, IEditorialDAO editorialDAO,
                           IReservacionDAO reservacionDAO, IPagoDAO pagoDAO,
                           MotorNotificaciones motorNotificaciones) {
        this.view = view;
        this.gestor = gestor;
        this.standDAO = standDAO;
        this.editorialDAO = editorialDAO;
        this.reservacionDAO = reservacionDAO;
        this.pagoDAO = pagoDAO;
        this.motorNotificaciones = motorNotificaciones;

        this.view.addActualizarListener(e -> cargarTablaStands());
        this.view.addReservarListener(e -> reservarStand());
        this.view.addPagarListener(e -> registrarPago());
        this.view.addPagosMesListener(e -> consultarPagosPorMes());
        this.view.addPagosEditorialListener(e -> consultarPagosPorEditorial());
        this.view.addNotificacionesListener(e -> ejecutarNotificaciones());
        this.view.addEditorialesListener(e -> listarEditoriales());

        cargarTablaStands();
    }

    public void cargarTablaStands() {
        try {
            view.limpiarTabla();
            List<Stand> stands = standDAO.listarTodos();
            for (Stand s : stands) {
                Reservacion res = reservacionDAO.buscarActivaPorStand(s.getId());
                double costoTotal = gestor.calcularCostoTotal(s);
                String nombreEditorial = (res != null && res.getEditorial() != null) ? res.getEditorial().getNombre() : "—";
                double pagado = (res != null) ? res.getMontoPagado() : 0.0;
                double saldo = (res != null) ? gestor.calcularSaldoPendiente(res) : costoTotal;

                view.agregarFilaStand(new Object[]{
                    s.getId(),
                    s.getMetrosCuadrados() + " m²",
                    String.format("$%.2f", costoTotal),
                    s.getEstado().name(),
                    nombreEditorial,
                    String.format("$%.2f", pagado),
                    String.format("$%.2f", saldo)
                });
            }
        } catch (PersistenciaException ex) {
            view.mostrarError("Error de BD [" + ex.getEntidadAfectada() + " - " + ex.getOperacionCRUD() + "]: " + ex.getMessage());
        }
    }

    private void reservarStand() {
        String idStand = view.getIdStandSeleccionado();
        if (idStand == null) {
            view.mostrarError("Selecciona primero un stand de la tabla.");
            return;
        }
        try {
            Stand stand = standDAO.buscarPorId(idStand);
            if (stand == null) {
                view.mostrarError("Stand no encontrado en base de datos.");
                return;
            }
            String[] datos = view.pedirDatosEditorial(idStand);
            if (datos == null) return;
            if (datos[0].isEmpty() || datos[1].isEmpty()) {
                view.mostrarError("Debes ingresar nombre y correo de la editorial.");
                return;
            }
            Editorial nuevaEditorial = new Editorial("E-" + System.currentTimeMillis(), datos[0], datos[1]);
            if (gestor.reservarStand(stand, nuevaEditorial)) {
                view.mostrarInfo("Éxito", "Stand " + idStand + " reservado para " + datos[0] + ".");
                cargarTablaStands();
            }
        } catch (OperacionStandException ex) {
            view.mostrarError("Regla de negocio (" + ex.getIdStand() + "): " + ex.getMessage());
        } catch (PersistenciaException ex) {
            view.mostrarError("Error SQL [" + ex.getEntidadAfectada() + " - " + ex.getOperacionCRUD() + "]: " + ex.getMessage());
        }
    }

    private void registrarPago() {
        String idStand = view.getIdStandSeleccionado();
        if (idStand == null) {
            view.mostrarError("Selecciona un stand de la tabla para registrar un abono.");
            return;
        }
        try {
            Reservacion reserva = reservacionDAO.buscarActivaPorStand(idStand);
            if (reserva == null) {
                view.mostrarError("El stand " + idStand + " no tiene una reservación activa.");
                return;
            }
            double saldoPendiente = gestor.calcularSaldoPendiente(reserva);
            String input = view.pedirMontoPago(idStand, String.format("$%.2f", saldoPendiente));
            if (input == null || input.trim().isEmpty()) return;

            double monto = Double.parseDouble(input.trim());
            Pago pagoRegistrado = gestor.registrarPago(reserva, monto);
            view.mostrarInfo(
                "Abono Registrado",
                String.format("Pago #%d registrado por $%.2f.\nEstado del stand: %s\nSaldo restante: $%.2f",
                    pagoRegistrado.getIdPago(), pagoRegistrado.getMonto(),
                    reserva.getStand().getEstado(), gestor.calcularSaldoPendiente(reserva))
            );
            cargarTablaStands();
        } catch (NumberFormatException ex) {
            view.mostrarError("Monto inválido. Ingresa un valor numérico.");
        } catch (OperacionStandException ex) {
            view.mostrarError("Validación (" + ex.getIdStand() + "): " + ex.getMessage());
        } catch (PersistenciaException ex) {
            view.mostrarError("Error SQL [" + ex.getEntidadAfectada() + " - " + ex.getOperacionCRUD() + "]: " + ex.getMessage());
        }
    }

    private void consultarPagosPorMes() {
        try {
            int[] filtro = view.pedirMesYAnio();
            if (filtro == null) return;
            int anio = filtro[0];
            int mes = filtro[1];

            List<Pago> pagos = gestor.consultarPagosPorMes(anio, mes);
            if (pagos.isEmpty()) {
                view.mostrarInfo("Pagos por Mes", String.format("No se encontraron abonos registrados en %02d/%d.", mes, anio));
                return;
            }
            mostrarReportePagos(String.format("Pagos Realizados en %02d/%d", mes, anio), pagos);
        } catch (NumberFormatException ex) {
            view.mostrarError("Mes o año inválido. Ingresa números enteros.");
        } catch (OperacionStandException ex) {
            view.mostrarError(ex.getMessage());
        } catch (PersistenciaException ex) {
            view.mostrarError("Error SQL [" + ex.getEntidadAfectada() + " - " + ex.getOperacionCRUD() + "]: " + ex.getMessage());
        }
    }

    private void consultarPagosPorEditorial() {
        try {
            List<Editorial> editoriales = editorialDAO.listarTodas();
            if (editoriales.isEmpty()) {
                view.mostrarInfo("Pagos por Editorial", "No hay editoriales registradas en la base de datos.");
                return;
            }
            String[] opciones = new String[editoriales.size()];
            for (int i = 0; i < editoriales.size(); i++) {
                Editorial e = editoriales.get(i);
                opciones[i] = e.getId() + " | " + e.getNombre();
            }
            String elegida = view.seleccionarEditorial(opciones);
            if (elegida == null) return;

            String idEditorial = elegida.split(" \\| ")[0].trim();
            List<Pago> pagos = gestor.consultarPagosPorEditorial(idEditorial);
            if (pagos.isEmpty()) {
                view.mostrarInfo("Pagos por Editorial", "La editorial seleccionada aún no registra abonos.");
                return;
            }
            mostrarReportePagos("Historial de Pagos — " + elegida, pagos);
        } catch (PersistenciaException ex) {
            view.mostrarError("Error SQL [" + ex.getEntidadAfectada() + " - " + ex.getOperacionCRUD() + "]: " + ex.getMessage());
        }
    }

    private void mostrarReportePagos(String titulo, List<Pago> pagos) {
        List<Object[]> filas = new ArrayList<>();
        double suma = 0.0;
        for (Pago p : pagos) {
            suma += p.getMonto();
            filas.add(new Object[]{
                p.getIdPago(),
                "#" + p.getReservacion().getIdReservacion(),
                p.getReservacion().getStand().getId(),
                p.getReservacion().getEditorial().getNombre(),
                String.format("$%.2f", p.getMonto()),
                p.getFechaPago().format(FMT_FECHA)
            });
        }
        view.mostrarTablaPagos(titulo, filas, String.format("Total acumulado en consulta: $%.2f (%d abonos)", suma, pagos.size()));
    }

    private void ejecutarNotificaciones() {
        try {
            StringBuilder reporte = new StringBuilder();
            IObservadorAlerta observadorGUI = (editorial, mensaje) ->
                reporte.append("• Para: ").append(editorial.getNombre())
                       .append(" (").append(editorial.getEmailContacto()).append(")\n  ")
                       .append(mensaje).append("\n\n");

            motorNotificaciones.suscribir(observadorGUI);
            motorNotificaciones.procesarAlertas(reservacionDAO.listarActivas());
            motorNotificaciones.desuscribir(observadorGUI);

            if (reporte.length() == 0) {
                view.mostrarInfo("Notificaciones", "No hay alertas pendientes por vencer en este momento.");
            } else {
                view.mostrarInfo("Alertas Generadas", reporte.toString());
            }
        } catch (PersistenciaException ex) {
            view.mostrarError("Error al leer reservaciones: " + ex.getMessage());
        }
    }

    private void listarEditoriales() {
        try {
            List<Editorial> lista = editorialDAO.listarTodas();
            if (lista.isEmpty()) {
                view.mostrarInfo("Editoriales", "Aún no hay editoriales registradas en la base de datos.");
                return;
            }
            StringBuilder sb = new StringBuilder();
            for (Editorial e : lista) {
                sb.append("• ").append(e.getNombre()).append(" — ").append(e.getEmailContacto()).append("\n");
            }
            view.mostrarInfo("Editoriales Registradas", sb.toString());
        } catch (PersistenciaException ex) {
            view.mostrarError("Error al leer editoriales: " + ex.getMessage());
        }
    }
}