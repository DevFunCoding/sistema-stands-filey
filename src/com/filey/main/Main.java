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

        demostrarOperacionesCRUD(standDAO, editorialDAO, reservacionDAO);

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            IGestorOperaciones gestor = new GestorOperacionesImpl(standDAO, editorialDAO, reservacionDAO);
            MotorNotificaciones motor = new MotorNotificaciones();
            motor.suscribir(new ObservadorConsola());

            FileyView view = new FileyView();
            new FileyController(view, gestor, standDAO, editorialDAO, reservacionDAO, motor);
            view.setVisible(true);
        });
    }

    private static void demostrarOperacionesCRUD(IStandDAO standDAO, IEditorialDAO editorialDAO, IReservacionDAO reservacionDAO) {
        try {
            System.out.println("\n============================================================");
            System.out.println("  2. DEMOSTRACIÓN DE OPERACIONES CRUD POR ENTIDAD");
            System.out.println("============================================================");

            // --- CRUD ENTIDAD 1: STAND ---
            System.out.println("\n[ENTIDAD: STAND]");
            Stand standDemo = new Stand("Z9", 8.0, 950.0, EstadoStand.DISPONIBLE);
            standDAO.insertar(standDemo);
            System.out.println("  -> CREATE: Stand Z9 insertado.");
            standDAO.actualizarEstado("Z9", EstadoStand.BLOQUEADO);
            System.out.println("  -> UPDATE: Estado de Z9 actualizado a BLOQUEADO.");
            System.out.println("  -> READ (Lista actual de Stands):");
            for (Stand s : standDAO.listarTodos()) {
                System.out.printf("     * %s | %.1f m² | $%.2f/m² | %s%n",
                        s.getId(), s.getMetrosCuadrados(), s.getValorMetroCuadrado(), s.getEstado());
            }

            // --- CRUD ENTIDAD 2: EDITORIAL ---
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

            // --- CRUD ENTIDAD 3: RESERVACIÓN ---
            System.out.println("\n[ENTIDAD: RESERVACIÓN]");
            standDAO.actualizarEstado("Z9", EstadoStand.DISPONIBLE);
            Reservacion resDemo = new Reservacion(0, standDemo, edDemo, 0.0,
                    LocalDateTime.now().plusHours(12), LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(5), true);
            reservacionDAO.registrarReservacion(resDemo);
            System.out.println("  -> CREATE: Reservación #" + resDemo.getIdReservacion() + " creada para Stand Z9.");
            reservacionDAO.actualizarPago(resDemo.getIdReservacion(), 1500.0);
            System.out.println("  -> UPDATE: Abono de $1,500.00 registrado.");
            System.out.println("  -> READ (Lista actual de Reservaciones Activas):");
            for (Reservacion r : reservacionDAO.listarActivas()) {
                System.out.printf("     * Reserva #%d | Stand: %s | Editorial: %s | Pagado: $%.2f%n",
                        r.getIdReservacion(), r.getStand().getId(), r.getEditorial().getNombre(), r.getMontoPagado());
            }

            // --- DELETE (Limpieza de registros de prueba) ---
            reservacionDAO.cancelarReservacion(resDemo.getIdReservacion(), "Z9");
            editorialDAO.eliminar("ED-TEST");
            standDAO.eliminar("Z9");
            System.out.println("\n  -> DELETE: Registros temporales (Reserva, ED-TEST, Stand Z9) eliminados limpiamente.");
            System.out.println("============================================================\n");

        } catch (PersistenciaException ex) {
            System.err.printf("[EXCEPCIÓN CAPTURADA] Entidad: %s | Operación: %s | Detalle: %s%n",
                    ex.getEntidadAfectada(), ex.getOperacionCRUD(), ex.getMessage());
        }
    }
}