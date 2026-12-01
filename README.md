# Sistema Administrativo FILEY


## CHANGE LOG PD7


Se añadieron dos nuevos bloques de consulta dentro del método `demostrarOperacionesCRUD()` en la clase principal (`Main`), el cual ejecuta una simulación interna del sistema para verificar el estado financiero de las reservaciones activas:

1. **Reservaciones liquidadas:** Recorre la lista de reservaciones activas, calcula el costo total multiplicando los metros cuadrados del stand por su valor unitario y compara si el monto pagado cubre dicho total (`montoPagado >= costoTotal`). Si la condición se cumple, imprime el detalle en consola.
2. **Reservaciones con saldo pendiente:** Realiza el mismo recorrido y cálculo de costo total, pero obtiene la diferencia restante (`costoTotal - montoPagado`). Si el saldo pendiente es mayor a cero, despliega la información de la reserva junto con el desglose del monto pagado y el adeudo.

### Código implementado

```java
System.out.println("\n  -> READ (Reservaciones que YA CUBRIERON la totalidad de su costo):");
for (Reservacion r : reservacionDAO.listarActivas()) {
    double costoTotal = r.getStand().getMetrosCuadrados() * r.getStand().getValorMetroCuadrado();
    if (r.getMontoPagado() >= costoTotal) {
        System.out.printf("     * Reserva #%d | Stand: %s | Editorial: %s | Total Pagado: \$%.2f%n",
                r.getIdReservacion(), r.getStand().getId(), r.getEditorial().getNombre(),
                r.getMontoPagado());
    }
}

System.out.println("\n  -> READ (Reservaciones con PAGO PENDIENTE por cubrir):");
for (Reservacion r : reservacionDAO.listarActivas()) {
    double costoTotal = r.getStand().getMetrosCuadrados() * r.getStand().getValorMetroCuadrado();
    double pendiente = costoTotal - r.getMontoPagado();
    if (pendiente > 0) {
        System.out.printf("     * Reserva #%d | Stand: %s | Editorial: %s | Costo Total: \$%.2f | Pagado: \(\%.2f \vert{} Pendiente:\)%.2f%n",
                r.getIdReservacion(), r.getStand().getId(), r.getEditorial().getNombre(),
                costoTotal, r.getMontoPagado(), pendiente);
    }
}
```










### Gestión de stands, reservaciones y pagos parciales mediante Java, JDBC y MVC

Este proyecto consiste en una aplicación de escritorio desarrollada en Java por **Salomón Jesús Balam Chuc** para administrar los stands, las editoriales, las reservaciones y los pagos parciales (abonos) de la Feria Internacional de la Lectura Yucatán (FILEY).

El sistema permite controlar espacios disponibles, registrar editoriales, gestionar reservaciones con fechas límite y registrar cada abono parcial asociado a una reservación, permitiendo consultar tanto los pagos realizados en un mes específico como el historial de abonos por editorial. Para almacenar la información se utiliza una base de datos MySQL (`filey_db`), conectada mediante JDBC.

El desarrollo está organizado bajo el patrón **MVC (Modelo-Vista-Controlador)**, separando la interfaz gráfica, la lógica del sistema y el acceso a la base de datos. También se implementan los patrones **DAO**, **Singleton** y **Observer**.

---

## Video de presentación (< 5 minutos)

- **Ver demostración del diseño:** [Abrir video de presentación FILEY](https://files.catbox.moe/hwx0nb.mp4)
---

## Diagrama Entidad-Relación (Base de Datos `filey_db`)

![Diagrama Entidad-Relación FILEY](docs/diagrama-er.svg)

### Evolución de entidades y cambio en las relaciones
Respecto a la versión anterior (3 entidades), se incorporó la entidad **`PAGOS`** (`pagos`) para normalizar el historial financiero de las reservaciones:
- **Relación nueva (`RESERVACIONES 1 ──< 0..N PAGOS`):** Una reservación puede recibir múltiples pagos parciales (abonos) en distintas fechas antes de su `limite_pago_total`, mientras que cada pago pertenece a una única reservación (`id_reservacion` FK).
- **Integridad de acumulados:** El campo `monto_pagado` en `reservaciones` se mantiene como saldo acumulado sincronizado automáticamente mediante transacciones JDBC cada vez que se registra, edita o elimina un registro en `pagos`.

---

## Diagrama de Clases

El siguiente diagrama muestra la estructura del sistema, separando explícitamente la gestión de la conexión (`ConexionDB`) de las operaciones CRUD por entidad (`*DAOImpl`), el manejo de excepciones y la arquitectura MVC.

![Diagrama de clases UML](docs/diagrama-clases.svg)

---

## Funcionalidades principales

- **Conexión con MySQL:** La conexión JDBC se centraliza en `ConexionDB` (Singleton), mientras que las consultas se ejecutan mediante la capa DAO con `PreparedStatement`.
- **Administración de stands:** Gestiona dimensiones ($m^2$), costo por metro cuadrado y estados (`DISPONIBLE`, `RESERVADO`, `OCUPADO`, `BLOQUEADO`).
- **Registro de editoriales:** Administra el catálogo de editoriales participantes (`id`, `nombre`, `email_contacto`).
- **Gestión de reservaciones:** Vincula una editorial con un stand y controla las fechas límite de reserva, pronto pago y liquidación total.
- **Control de pagos parciales y estados:** Cada abono se registra individualmente con su fecha y hora en `pagos`, validando que no exceda el saldo pendiente ni ocurra después de `limite_pago_total`. Al cubrir al menos el **15 %** del costo total del stand, su estado cambia automáticamente de `RESERVADO` a `OCUPADO`.
- **Consultas de pagos:** Permite filtrar los abonos realizados en un **mes y año específicos** (`YEAR(fecha_pago)` y `MONTH(fecha_pago)`) y consultar el historial completo de pagos de una **editorial / reservación específica**.
- **Sistema de notificaciones:** Evalúa vencimientos de reserva, pronto pago y liquidación total sobre reservaciones activas mediante el patrón **Observer**.
- **Interfaz gráfica:** Implementada en Java Swing (`FileyView`) con tabla de saldos y diálogos de reporte coordinados por `FileyController`.

---

## Estrategia de división de operaciones CRUD por entidad

Para evitar el acoplamiento entre la lógica de negocio y las consultas SQL, se aplicó el patrón **DAO** separando `ConexionDB` de las operaciones CRUD de cada una de las 4 entidades en `com.filey.persistencia`:

| Entidad | Interfaz / Clase DAO | Create (Inserción) | Read (Lectura) | Update (Actualización) | Delete (Eliminación) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Stand** | `IStandDAO` / `StandDAOImpl` | `insertar(Stand)` | `listarTodos()`, `buscarPorId(String)` | `actualizarEstado(String, EstadoStand)` | `eliminar(String)` |
| **Editorial** | `IEditorialDAO` / `EditorialDAOImpl` | `insertar(Editorial)` | `listarTodas()`, `buscarPorId(String)` | `actualizar(Editorial)` | `eliminar(String)` |
| **Reservación** | `IReservacionDAO` / `ReservacionDAOImpl` | `registrarReservacion(Reservacion)` *(Transaccional)* | `listarActivas()`, `buscarActivaPorStand(String)` *(INNER JOIN)* | `actualizarPago(int, double)` | `cancelarReservacion(int, String)` *(Transaccional)* |
| **Pago** | `IPagoDAO` / `PagoDAOImpl` | `registrarPago(Pago)` *(Transaccional)* | `listarTodos()`, `listarPorMes(int, int)`, `listarPorEditorial(String)`, `listarPorReservacion(int)` | `actualizarMonto(int, double)` *(Transaccional)* | `eliminar(int)` *(Transaccional)* |

- **Estrategia aplicada a `PAGOS`:** Dado que cada abono parcial modifica tanto el detalle histórico (`pagos`) como el monto acumulado de la reservación (`reservaciones.monto_pagado`), `PagoDAOImpl` encapsula las operaciones `CREATE`, `UPDATE` y `DELETE` dentro de transacciones JDBC explícitas (`setAutoCommit(false)`, `commit()`, `rollback()`). Para lectura (`READ`), emplea una consulta base con `INNER JOIN` entre `pagos`, `reservaciones`, `stands` y `editoriales`, aplicando filtros SQL por mes/año (`YEAR`/`MONTH`) o por identificador de editorial/reservación.

---

## Manejo de excepciones del sistema

Las excepciones personalizadas se ubican en el paquete **`com.filey.excepciones`**, complementándose con excepciones estándar de Java:

| Excepción | Paquete / Ubicación | Clases que la disparan (`throws`) | Argumentos del constructor | Propósito |
| :--- | :--- | :--- | :--- | :--- |
| **`PersistenciaException`** | `com.filey.excepciones` | `StandDAOImpl`, `EditorialDAOImpl`, `ReservacionDAOImpl`, `PagoDAOImpl` (propagada por `GestorOperacionesImpl`) | `(String mensaje, String entidadAfectada, String operacionCRUD, Throwable causa)` | Encapsula fallos de `SQLException` detallando la entidad (`"Stand"`, `"Editorial"`, `"Reservacion"`, `"Pago"`), la operación (`"CREATE"`, `"READ"`, `"UPDATE"`, `"DELETE"`) y la causa original (`Throwable`). |
| **`OperacionStandException`** | `com.filey.excepciones` | `GestorOperacionesImpl` | `(String mensaje, String idStand)` | Valida reglas de negocio: stand no disponible, monto $\le 0$, abono mayor al saldo pendiente, pago fuera de `limite_pago_total` o parámetros de mes inválidos. |
| **`SQLException`** | `java.sql` (Nativa JDBC) | `ConexionDB` (`getConexion()`) | `(String reason, String SQLState, int vendorCode)` | Señala fallos de conexión, credenciales incorrectas o driver ausente al obtener la conexión Singleton. |
| **`NumberFormatException`** | `java.lang` (Nativa Java) | `FileyController` (`registrarPago()`, `consultarPagosPorMes()`) | `(String s)` | Captura entradas no numéricas ingresadas por el usuario en los cuadros de diálogo de abono o filtro de fecha. |

---

## Estructura del proyecto

```text
sistema-stands-filey/
├── Database/
│   └── filey_db.sql                        # Script DDL y datos iniciales (4 tablas)
├── docs/
│   ├── diagrama-clases.svg                 # Diagrama de clases UML
│   └── diagrama-er.svg                     # Diagrama Entidad-Relación
├── lib/
│   └── mysql-connector-j-26.10.0.jar
├── src/com/filey/
│   ├── controlador/
│   │   └── FileyController.java            # Controlador MVC
│   ├── datos/
│   │   ├── Editorial.java                  # Entidad Editorial
│   │   ├── EstadoStand.java                # Enumerado de estados del Stand
│   │   ├── Pago.java                       # Entidad Pago (abonos parciales)
│   │   ├── Reservacion.java                # Entidad asociativa Reservacion
│   │   └── Stand.java                      # Entidad Stand
│   ├── excepciones/
│   │   ├── OperacionStandException.java    # Excepciones de reglas de negocio
│   │   └── PersistenciaException.java      # Excepciones de la capa DAO / SQL
│   ├── logica/
│   │   ├── GestorOperacionesImpl.java
│   │   └── IGestorOperaciones.java
│   ├── main/
│   │   └── Main.java                       # Verificación BD + CRUD 4 entidades + MVC
│   ├── notificaciones/
│   │   ├── IObservadorAlerta.java
│   │   ├── MotorNotificaciones.java
│   │   └── ObservadorConsola.java
│   ├── persistencia/
│   │   ├── ConexionDB.java                 # Singleton de conexión JDBC
│   │   ├── EditorialDAOImpl.java
│   │   ├── IEditorialDAO.java
│   │   ├── IPagoDAO.java
│   │   ├── IReservacionDAO.java
│   │   ├── IStandDAO.java
│   │   ├── PagoDAOImpl.java                # CRUD y filtros de pagos (mes/editorial)
│   │   ├── ReservacionDAOImpl.java         # Control transaccional de reservas
│   │   └── StandDAOImpl.java
│   └── vista/
│       └── FileyView.java                  # Interfaz gráfica en Swing
├── Correr_Programa.bat                     # Compilación y ejecución
└── README.md