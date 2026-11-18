package com.utn.bolsines.gestor;

import com.utn.bolsines.gestor.excepciones.ErrorDeNegocioException;
import com.utn.bolsines.modelo.ComisionMedica;
import com.utn.bolsines.modelo.Empleado;
import com.utn.bolsines.modelo.Sesion;
import com.utn.bolsines.modelo.Usuario;
import com.utn.bolsines.repositorio.EmpleadoRepository;
import com.utn.bolsines.repositorio.SesionRepository;
import com.utn.bolsines.repositorio.UsuarioRepository;
import com.utn.bolsines.servicio.PasswordHasher;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso mínimo de sesión (RF-001 a RF-005, RF-007, RF-008, D-7, ADR-006).
 *
 * <p>Verifica las credenciales contra los datos almacenados, registra una
 * {@link Sesion} con el identificador UUID que genera la entidad y la fecha/hora
 * del {@link Clock} del servidor —nunca de {@code LocalDateTime.now()}—, y
 * permite recuperar o cerrar la sesión por su identificador (P-4).</p>
 *
 * <p>El login no revela cuál de los dos datos falló (RF-002, CL-002): usuario
 * inexistente y contraseña incorrecta producen el mismo código y el mismo
 * mensaje. Las contraseñas se comparan con {@link PasswordHasher} y nunca se
 * devuelven ni se registran (NRF-006).</p>
 *
 * <p>La entidad {@link Sesion} no sale del gestor: el controller de la API
 * recibe los records de resultado definidos acá.</p>
 */
@Service
@Transactional
public class GestorSesion {

    private static final String MENSAJE_CREDENCIALES =
            "El usuario o la contraseña no son correctos.";

    private static final String MENSAJE_SESION_INVALIDA =
            "La sesión no es válida. Inicie sesión nuevamente.";

    private final UsuarioRepository usuarioRepository;

    private final EmpleadoRepository empleadoRepository;

    private final SesionRepository sesionRepository;

    private final PasswordHasher passwordHasher;

    private final Clock clock;

    public GestorSesion(UsuarioRepository usuarioRepository, EmpleadoRepository empleadoRepository,
                        SesionRepository sesionRepository, PasswordHasher passwordHasher, Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.empleadoRepository = empleadoRepository;
        this.sesionRepository = sesionRepository;
        this.passwordHasher = passwordHasher;
        this.clock = clock;
    }

    /**
     * Inicia una sesión si las credenciales son válidas (RF-001, RF-002).
     *
     * @param usuario  nombre de usuario ingresado
     * @param password contraseña en claro ingresada; no se persiste ni se registra
     * @return la sesión creada con su identificador, el usuario, el rol y la CM
     * @throws ErrorDeNegocioException {@code CREDENCIALES_INVALIDAS} si el
     *                                 usuario no existe o la contraseña no
     *                                 corresponde
     */
    public SesionAutenticada iniciarSesion(String usuario, String password) {
        if (usuario == null || usuario.isBlank() || password == null || password.isEmpty()) {
            throw credencialesInvalidas();
        }
        Usuario encontrado = usuarioRepository.findByNombre(usuario.trim())
                .orElseThrow(GestorSesion::credencialesInvalidas);
        if (!passwordHasher.matches(password, encontrado.getPassword())) {
            throw credencialesInvalidas();
        }
        Empleado empleado = empleadoRepository.findByUsuarioNombre(encontrado.getNombre())
                .orElseThrow(GestorSesion::sinEmpleadoAsociado);
        Sesion sesion = new Sesion(encontrado, LocalDateTime.now(clock));
        sesionRepository.save(sesion);
        return armarSesion(sesion, empleado);
    }

    /**
     * Recupera la sesión activa y el usuario logueado (RF-004, CL-012).
     *
     * @param sesionId identificador que llega en {@code X-Sesion-Id}
     * @return los datos de la sesión activa
     * @throws ErrorDeNegocioException {@code SESION_INVALIDA} si el
     *                                 identificador está vacío, no existe o
     *                                 corresponde a una sesión cerrada
     */
    @Transactional(readOnly = true)
    public SesionAutenticada obtenerSesionActual(String sesionId) {
        Sesion sesion = buscarSesionActiva(sesionId);
        Empleado empleado = empleadoRepository.findByUsuarioNombre(sesion.getUsuario().getNombre())
                .orElseThrow(GestorSesion::sinEmpleadoAsociado);
        return armarSesion(sesion, empleado);
    }

    /**
     * Sesión actual del pedido como entidad, para que el gestor del CU le pida
     * {@code getUsuarioLogueado()} como en la dinámica del análisis (D-31).
     *
     * @param sesionId identificador que llega en {@code X-Sesion-Id}
     * @return la sesión abierta con ese identificador
     * @throws ErrorDeNegocioException {@code SESION_INVALIDA} si el
     *                                 identificador está vacío, no existe o
     *                                 corresponde a una sesión cerrada
     */
    @Transactional(readOnly = true)
    public Sesion buscarSesionActual(String sesionId) {
        return buscarSesionActiva(sesionId);
    }

    /**
     * Cierra la sesión (RF-005): registra la fecha/hora de fin con el reloj del
     * servidor y deja el identificador sin operar.
     *
     * @param sesionId identificador de la sesión activa
     * @throws ErrorDeNegocioException {@code SESION_INVALIDA} si no existe o ya
     *                                 estaba cerrada
     */
    public void cerrarSesion(String sesionId) {
        Sesion sesion = buscarSesionActiva(sesionId);
        sesion.cerrar(LocalDateTime.now(clock));
        sesionRepository.save(sesion);
    }

    private Sesion buscarSesionActiva(String sesionId) {
        if (sesionId == null || sesionId.isBlank()) {
            throw sesionInvalida();
        }
        return sesionRepository.findByIdAndFechaHoraFinIsNull(sesionId)
                .orElseThrow(GestorSesion::sesionInvalida);
    }

    private SesionAutenticada armarSesion(Sesion sesion, Empleado empleado) {
        ComisionMedica comision = empleado.getAsignadoA();
        ComisionMedicaResultado comisionMedica = comision == null ? null
                : new ComisionMedicaResultado(comision.getCodigo(), comision.getNombre());
        String rol = empleado.getRol() == null ? null : empleado.getRol().getNombre();
        return new SesionAutenticada(sesion.getId(), sesion.getUsuario().getNombre(), rol, comisionMedica);
    }

    private static ErrorDeNegocioException credencialesInvalidas() {
        return new ErrorDeNegocioException(ErrorDeNegocioException.CREDENCIALES_INVALIDAS,
                MENSAJE_CREDENCIALES);
    }

    private static ErrorDeNegocioException sesionInvalida() {
        return new ErrorDeNegocioException(ErrorDeNegocioException.SESION_INVALIDA,
                MENSAJE_SESION_INVALIDA);
    }

    private static ErrorDeNegocioException sinEmpleadoAsociado() {
        return new ErrorDeNegocioException(ErrorDeNegocioException.SIN_PERMISO,
                "El usuario no tiene un empleado asociado.");
    }

    /**
     * Resultado del login o de la consulta de la sesión actual.
     *
     * @param sesionId       identificador UUID que el frontend conserva en memoria
     * @param usuario        nombre del usuario logueado
     * @param rol            nombre del rol del empleado (EB, ED, GCM)
     * @param comisionMedica CM asignada al empleado, o {@code null} si no tiene
     */
    public record SesionAutenticada(String sesionId, String usuario, String rol,
                                    ComisionMedicaResultado comisionMedica) {
    }

    /**
     * Resumen de la comisión médica del empleado logueado.
     *
     * @param codigo código de la CM (por ejemplo, {@code CMC})
     * @param nombre nombre de la CM
     */
    public record ComisionMedicaResultado(String codigo, String nombre) {
    }
}
