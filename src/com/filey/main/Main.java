package com.filey.main;

import com.filey.controlador.FileyController;
import com.filey.datos.*;
import com.filey.excepciones.PersistenciaException;
import com.filey.logica.GestorOperacionesImpl;
import com.filey.logica.IGestorOperaciones;
import com.filey.notificaciones.MotorNotificaciones;
import com.filey.notificaciones.ObservadorConsola;
import com.filey.persistencia.*;
import com.filey.vista.FileyView;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;

public class Main {
    public static void main(String[] args) {
        System.out.println("============================================================");
        System.out.println("  1. VERIFICACIÓN DE CONEXIÓN JDBC (filey_db)");
        System.out.println("============================================================");
        try {
            Connection conn = ConexionDB.getConexion();
            System.out.println("[OK] Conexión establecida con: " + conn.getMetaData().getURL());
        } catch (SQLException e) {
            System.err.println("[ERROR CRÍTICO] Fallo de conexión JDBC: " + e.getMessage());
            return;
        }

        IStandDAO standDAO = new StandDAOImpl();
        IEditorialDAO editorialDAO = new EditorialDAOImpl();
        IReservacionDAO reservacionDAO = new ReservacionDAOImpl();
        IPagoDAO pagoDAO = new PagoDAOImpl();

        demostrarOperacionesCRUD(standDAO, editorialDAO, reservacionDAO, pagoDAO);

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            IGestorOperaciones gestor = new GestorOperacionesImpl(standDAO, editorialDAO, reservacionDAO, pagoDAO);
            MotorNotificaciones motor = new MotorNotificaciones();
            motor.suscribir(new ObservadorConsola());

            FileyView view = new FileyView();
            new FileyController(view, gestor, standDAO, editorialDAO, reservacionDAO, pagoDAO, motor);
            view.setVisible(true);
        });
    }

    private static void demostrarOperacionesCRUD(IStandDAO standDAO, IEditorialDAO editorialDAO,
                                                 IReservacionDAO reservacionDAO, IPagoDAO pagoDAO) {
        try {
            System.out.println("\n============================================================");
            System.out.println("  2. DEMOSTRACIÓN DE OPERACIONES CRUD (4 ENTIDADES)");
            System.out.println("============================================================");

            // --- ENTIDAD 1: STAND ---
            System.out.println("\n[ENTIDAD: STAND]");
            Stand standDemo = new Stand("Z9", 8.0, 950.0, EstadoStand.DISPONIBLE);
            standDAO.insertar(standDemo);
            System.out.println("  -> CREATE: Stand Z9 insertado.");
            standDAO.actualizarEstado("Z9", EstadoStand.BLOQUEADO);
            System.out.println("  -> UPDATE: Estado de Z9 actualizado a BLOQUEADO.");
            standDAO.actualizarEstado("Z9", EstadoStand.DISPONIBLE);
            System.out.println("  -> READ (Lista actual de Stands):");
            for (Stand s : standDAO.listarTodos()) {
                System.out.printf("     * %s | %.1f m² | $%.2f/m² | %s%n",
                        s.getId(), s.getMetrosCuadrados(), s.getValorMetroCuadrado(), s.getEstado());
            }

            // --- ENTIDAD 2: EDITORIAL ---
            System.out.println("\n[ENTIDAD: EDITORIAL]");
            Editorial edDemo = new Editorial("ED-TEST", "Editorial Demo", "demo@filey.mx");
            editorialDAO.insertar(edDemo);
            System.out.println("  -> CREATE: Editorial ED-TEST insertada.");
            edDemo = new Editorial("ED-TEST", "Editorial Demo Actualizada", "contacto@filey.mx");
            editorialDAO.actualizar(edDemo);
            System.out.println("  -> UPDATE: Editorial ED-TEST actualizada.");
            System.out.println("  -> READ (Lista actual de Editoriales):");
            for (Editorial e : editorialDAO.listarTodas()) {
                System.out.printf("     * %s | %s | %s%n", e.getId(), e.getNombre(), e.getEmailContacto());
            }

            // --- ENTIDAD 3: RESERVACIÓN ---
            System.out.println("\n[ENTIDAD: RESERVACIÓN]");
            Reservacion resDemo = new Reservacion(0, standDemo, edDemo, 0.0,
                    LocalDateTime.now().plusHours(12), LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(5), true);
            reservacionDAO.registrarReservacion(resDemo);
            System.out.println("  -> CREATE: Reservación #" + resDemo.getIdReservacion() + " creada para Stand Z9.");
            System.out.println("  -> READ (Lista actual de Reservaciones Activas):");
            for (Reservacion r : reservacionDAO.listarActivas()) {
                System.out.printf("     * Reserva #%d | Stand: %s | Editorial: %s | Pagado: $%.2f%n",
                        r.getIdReservacion(), r.getStand().getId(), r.getEditorial().getNombre(), r.getMontoPagado());
            }

            // --- ENTIDAD 4: PAGO ---
            System.out.println("\n[ENTIDAD: PAGO]");
            LocalDateTime ahora = LocalDateTime.now();
            Pago pago1 = new Pago(0, resDemo, 1200.0, ahora);
            Pago pago2 = new Pago(0, resDemo, 800.0, ahora);
            pagoDAO.registrarPago(pago1);
            pagoDAO.registrarPago(pago2);
            System.out.println("  -> CREATE: Registrados Pago #" + pago1.getIdPago() + " ($1,200.00) y Pago #" + pago2.getIdPago() + " ($800.00).");
            pagoDAO.actualizarMonto(pago2.getIdPago(), 950.0);
            System.out.println("  -> UPDATE: Pago #" + pago2.getIdPago() + " actualizado a $950.00.");

            System.out.printf("  -> READ (Pagos realizados en el mes %02d/%d):%n", ahora.getMonthValue(), ahora.getYear());
            for (Pago p : pagoDAO.listarPorMes(ahora.getYear(), ahora.getMonthValue())) {
                System.out.printf("     * Pago #%d | Reserva #%d | Editorial: %s | Monto: $%.2f | Fecha: %s%n",
                        p.getIdPago(), p.getReservacion().getIdReservacion(),
                        p.getReservacion().getEditorial().getNombre(), p.getMonto(), p.getFechaPago().toLocalDate());
            }

            System.out.println("  -> READ (Pagos realizados por la Editorial ED-TEST):");
            for (Pago p : pagoDAO.listarPorEditorial("ED-TEST")) {
                System.out.printf("     * Pago #%d | Stand: %s | Monto: $%.2f%n",
                        p.getIdPago(), p.getReservacion().getStand().getId(), p.getMonto());
            }
            
             System.out.println("\n  -> READ (Reservaciones que YA CUBRIERON la totalidad de su costo):");
            for (Reservacion r : reservacionDAO.listarActivas()) {
                double costoTotal = r.getStand().getMetrosCuadrados() * r.getStand().getValorMetroCuadrado();
                if (r.getMontoPagado() >= costoTotal) {
                    System.out.printf("     * Reserva #%d | Stand: %s | Editorial: %s | Total Pagado: $%.2f%n",
                            r.getIdReservacion(), r.getStand().getId(),
                            r.getEditorial().getNombre(), r.getMontoPagado());
                }
            }

            System.out.println("\n  -> READ (Reservaciones con PAGO PENDIENTE por cubrir):");
            for (Reservacion r : reservacionDAO.listarActivas()) {
                double costoTotal = r.getStand().getMetrosCuadrados() * r.getStand().getValorMetroCuadrado();
                double pendiente = costoTotal - r.getMontoPagado();
                if (pendiente > 0) {
                    System.out.printf("     * Reserva #%d | Stand: %s | Editorial: %s | Costo Total: $%.2f | Pagado: $%.2f | Pendiente: $%.2f%n",
                            r.getIdReservacion(), r.getStand().getId(), r.getEditorial().getNombre(),
                            costoTotal, r.getMontoPagado(), pendiente);
                }
            }

             System.out.println("  -> READ (Lista actual de Stands):");
            for (Stand s : standDAO.listarTodos()) {
                System.out.printf("     * %s | %.1f m² | $%.2f/m² | %s%n",
                        s.getId(), s.getMetrosCuadrados(), s.getValorMetroCuadrado(), s.getEstado());
            }
            // --- DELETE (Limpieza ordenada respetando llaves foráneas) ---
            pagoDAO.eliminar(pago1.getIdPago());
            pagoDAO.eliminar(pago2.getIdPago());
            reservacionDAO.cancelarReservacion(resDemo.getIdReservacion(), "Z9");
            editorialDAO.eliminar("ED-TEST");
            standDAO.eliminar("Z9");
            System.out.println("\n  -> DELETE: Registros temporales (Pagos, Reserva, ED-TEST, Stand Z9) eliminados limpiamente.");
            System.out.println("============================================================\n");

        } catch (PersistenciaException ex) {
            System.err.printf("[EXCEPCIÓN CAPTURADA] Entidad: %s | Operación: %s | Detalle: %s%n",
                    ex.getEntidadAfectada(), ex.getOperacionCRUD(), ex.getMessage());
        }
    }
}