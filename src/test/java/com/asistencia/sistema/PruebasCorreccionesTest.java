package com.asistencia.sistema;

import com.asistencia.sistema.config.UsuarioInicializador;
import com.asistencia.sistema.model.*;
import com.asistencia.sistema.repository.*;
import com.asistencia.sistema.service.*;
import java.time.*;
import java.util.List;
import java.util.concurrent.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(PruebasCorreccionesTest.RelojPrueba.class)
class PruebasCorreccionesTest {
    private static final String CLAVE = "TestAdministrator123!";
    private static final LocalDate HOY = LocalDate.of(2026, 11, 18);
    @Autowired MockMvc mvc;
    @Autowired MarcacionService marcaciones;
    @MockitoSpyBean UsuarioRepository usuarios;
    @Autowired AreaRepository areas;
    @Autowired HorarioRepository horarios;
    @Autowired EmpleadoRepository empleados;
    @Autowired AsistenciaRepository asistencias;
    @Autowired AuditoriaRepository auditorias;
    @Autowired PasswordEncoder encoder;
    @MockitoSpyBean AuditoriaService auditoria;
    Area area;
    Horario horario;
    Empleado empleado;
    MockHttpSession sesion;

    @TestConfiguration
    static class RelojPrueba {
        static final java.util.concurrent.atomic.AtomicReference<Instant> instante = new java.util.concurrent.atomic.AtomicReference<>(Instant.parse("2026-11-18T15:00:31Z"));
        @Bean @Primary
        Clock relojFijo() {
            return new Clock() {
                @Override public ZoneId getZone() { return ZoneId.of("America/Lima"); }
                @Override public Clock withZone(ZoneId zona) { return Clock.fixed(instante.get(), zona); }
                @Override public Instant instant() { return instante.get(); }
            };
        }
    }

    @BeforeEach
    void preparar() throws Exception {
        RelojPrueba.instante.set(Instant.parse("2026-11-18T15:00:31Z"));
        asistencias.deleteAllInBatch();
        auditorias.deleteAllInBatch();
        empleados.deleteAllInBatch();
        areas.deleteAllInBatch();
        horarios.deleteAllInBatch();
        usuarios.deleteAllInBatch();
        cuenta("admin");
        area = areas.saveAndFlush(new Area("Sistemas", "Área de prueba"));
        horario = new Horario();
        horario.setNombre("Administrativo");
        horario.setHoraEntrada(LocalTime.of(8, 0));
        horario.setHoraSalida(LocalTime.of(17, 0));
        horario.setToleranciaMinutos(10);
        horario = horarios.saveAndFlush(horario);
        empleado = new Empleado();
        empleado.setDni("12345678");
        empleado.setNombres("Nombre");
        empleado.setApellidos("Apellido");
        empleado.setCorreo("prueba@example.invalid");
        empleado.setFechaIngreso(HOY.minusDays(30));
        empleado.setArea(area);
        empleado.setHorario(horario);
        empleado = empleados.saveAndFlush(empleado);
        sesion = login("admin");
    }

    Usuario cuenta(String nombre) {
        Usuario usuario = new Usuario();
        usuario.setNombreUsuario(nombre);
        usuario.setContrasena(encoder.encode(CLAVE));
        return usuarios.saveAndFlush(usuario);
    }

    MockHttpSession login(String usuario) throws Exception {
        return (MockHttpSession) mvc.perform(formLogin().user(usuario).password(CLAVE))
                .andExpect(status().is3xxRedirection()).andReturn().getRequest().getSession(false);
    }

    Asistencia registro() {
        Asistencia registro = new Asistencia();
        registro.setEmpleado(empleado);
        registro.setFecha(HOY);
        registro.setHoraEntrada(LocalTime.of(8, 0));
        registro.setEstado(EstadoAsistencia.PRESENTE);
        registro.capturarAsignacion(empleado);
        return asistencias.saveAndFlush(registro);
    }

    ResultActions guardarNueva() throws Exception {
        return mvc.perform(post("/asistencias/guardar").session(sesion).with(csrf())
                .param("idEmpleado", empleado.getIdEmpleado().toString()).param("fecha", HOY.toString())
                .param("horaEntrada", "08:00").param("estado", "PRESENTE"));
    }

    @Test
    void desactivarRevocaSesionAbierta() throws Exception {
        Usuario otro = cuenta("otroAdmin");
        MockHttpSession abierta = login("otroAdmin");
        mvc.perform(post("/usuarios/cambiar-estado/" + otro.getIdUsuario()).session(sesion).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/empleados").session(abierta)).andExpect(redirectedUrl("/login?sesionActualizada"));
        assertThat(abierta.isInvalid()).isTrue();
    }

    @Test
    void restablecerRevocaSesionAbierta() throws Exception {
        Usuario otro = cuenta("otroAdmin");
        MockHttpSession abierta = login("otroAdmin");
        mvc.perform(post("/usuarios/restablecer-contrasena/" + otro.getIdUsuario()).session(sesion).with(csrf())
                .param("nuevaContrasena", "NuevaContrasena123").param("confirmarContrasena", "NuevaContrasena123"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/empleados").session(abierta)).andExpect(redirectedUrl("/login?sesionActualizada"));
    }

    @Test
    void cambiarClavePropiaRevocaOtrasSesiones() throws Exception {
        MockHttpSession otra = login("admin");
        mvc.perform(post("/cuenta/cambiar-contrasena").session(sesion).with(csrf())
                .param("contrasenaActual", CLAVE).param("nuevaContrasena", "OtraClave123")
                .param("confirmarContrasena", "OtraClave123")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/empleados").session(otra)).andExpect(redirectedUrl("/login?sesionActualizada"));
    }

    @Test
    void nombresLargosConservanAuditoriaCompleta() throws Exception {
        empleado.setNombres("A".repeat(100));
        empleado.setApellidos("B".repeat(100));
        empleados.saveAndFlush(empleado);
        guardarNueva().andExpect(redirectedUrl("/asistencias"));
        assertThat(asistencias.count()).isEqualTo(1);
        assertThat(auditorias.findAll()).anySatisfy(evento -> {
            assertThat(evento.getAccion()).isEqualTo("ASISTENCIA REGISTRADA");
            assertThat(evento.getDetalle()).contains("A".repeat(100), "B".repeat(100));
            assertThat(evento.getDetalle().length()).isGreaterThan(255);
        });
    }

    @Test
    void falloAuditoriaRevierteAsistencia() {
        doThrow(new IllegalStateException("Fallo simulado de auditoría"))
                .when(auditoria).registrar(anyString(), eq("ASISTENCIA REGISTRADA"), anyString());
        assertThatThrownBy(this::guardarNueva).hasRootCauseMessage("Fallo simulado de auditoría");
        assertThat(asistencias.count()).isZero();
    }

    @Test
    void dosDesactivacionesConservanUnAdministrador() throws Exception {
        Usuario primero = usuarios.findByNombreUsuarioIgnoreCaseAndActivoTrue("admin").orElseThrow();
        Usuario segundo = cuenta("otroAdmin");
        MockHttpSession sesionOtro = login("otroAdmin");
        var salida = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var a = executor.submit(() -> { salida.await(); return mvc.perform(post("/usuarios/cambiar-estado/" + segundo.getIdUsuario()).session(sesion).with(csrf())).andReturn(); });
            var b = executor.submit(() -> { salida.await(); return mvc.perform(post("/usuarios/cambiar-estado/" + primero.getIdUsuario()).session(sesionOtro).with(csrf())).andReturn(); });
            salida.countDown();
            a.get(15, TimeUnit.SECONDS);
            b.get(15, TimeUnit.SECONDS);
        }
        assertThat(usuarios.countByActivoTrue()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void salidasSimultaneasProducenUnEvento() throws Exception {
        registro();
        var salida = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            Callable<Void> marcar = () -> {
                salida.await();
                mvc.perform(post("/marcacion").with(csrf()).param("tipo", "SALIDA").param("dni", empleado.getDni()))
                        .andExpect(status().is3xxRedirection());
                return null;
            };
            var a = executor.submit(marcar);
            var b = executor.submit(marcar);
            salida.countDown();
            a.get(15, TimeUnit.SECONDS);
            b.get(15, TimeUnit.SECONDS);
        }
        assertThat(asistencias.findAll().getFirst().getHoraSalida()).isEqualTo(LocalTime.of(10, 0, 31));
        assertThat(auditorias.findAll().stream().filter(a -> a.getAccion().equals("SALIDA REGISTRADA"))).hasSize(1);
    }

    @Test
    void clavesLargasDanMensaje() throws Exception {
        for (String clave : List.of("A".repeat(73), "ñ".repeat(40))) {
            mvc.perform(post("/usuarios/guardar").session(sesion).with(csrf()).param("nombreUsuario", "nuevoAdmin")
                    .param("contrasena", clave).param("confirmarContrasena", clave))
                    .andExpect(redirectedUrl("/usuarios/nuevo"))
                    .andExpect(flash().attribute("mensajeError", org.hamcrest.Matchers.containsString("72 bytes")));
        }
        assertThat(usuarios.count()).isEqualTo(1);
    }

    @Test
    void conflictoDeUnicidadAlGuardarDaMensajeYRevierteAuditoria() throws Exception {
        cuenta("repetido");
        long eventosAntes = auditorias.count();
        // Reproduce una comprobación que pasó antes de que otra solicitud insertara la cuenta.
        doReturn(false).when(usuarios).existsByNombreUsuarioIgnoreCase("repetido");
        mvc.perform(post("/usuarios/guardar").session(sesion).with(csrf())
                .param("nombreUsuario", "repetido").param("contrasena", CLAVE).param("confirmarContrasena", CLAVE))
                .andExpect(redirectedUrl("/usuarios")).andExpect(flash().attributeExists("mensajeError"));
        assertThat(usuarios.count()).isEqualTo(2);
        assertThat(auditorias.count()).isEqualTo(eventosAntes);
    }

    @Test
    void administradorExistentePermiteArrancarSinClaveInicial() {
        var repo = mock(UsuarioRepository.class);
        when(repo.countAdministradoresActivos()).thenReturn(1L);
        var inicializador = new UsuarioInicializador(repo, encoder, "", "");
        assertThatCode(inicializador::run).doesNotThrowAnyException();
    }

    @Test
    void erroresGenericosTienenPlantilla() throws Exception {
        mvc.perform(get("/error").requestAttr(jakarta.servlet.RequestDispatcher.ERROR_STATUS_CODE, 400))
                .andExpect(view().name("error/error")).andExpect(content().string(org.hamcrest.Matchers.containsString("400")));
    }

    @Test
    void formularioHorarioExplicaRangoInvalido() throws Exception {
        mvc.perform(post("/horarios/guardar").session(sesion).with(csrf()).param("nombre", "Invalido")
                .param("horaEntrada", "08:00").param("horaSalida", "07:00").param("toleranciaMinutos", "10"))
                .andExpect(view().name("horarios/formulario"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("La hora de salida debe ser posterior")));
    }

    @Test
    void formularioAsistenciaExplicaRangoInvalido() throws Exception {
        mvc.perform(post("/asistencias/guardar").session(sesion).with(csrf()).param("idEmpleado", empleado.getIdEmpleado().toString())
                .param("fecha", HOY.toString()).param("horaEntrada", "08:00").param("horaSalida", "07:00").param("estado", "PRESENTE"))
                .andExpect(view().name("asistencias/formulario"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("La hora de salida debe ser posterior")));
    }

    @Test
    void listadoMuestraBloqueoDeArea() throws Exception {
        var resultado = mvc.perform(post("/areas/cambiar-estado/" + area.getIdArea()).session(sesion).with(csrf())).andReturn();
        mvc.perform(get("/areas").session(sesion).flashAttrs(resultado.getFlashMap()))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("No se puede desactivar el área")));
    }

    @Test
    void historicoInactivoConservaAsignacionYClasificacion() throws Exception {
        Asistencia anterior = registro();
        horario.setHoraEntrada(LocalTime.of(7, 0));
        horarios.saveAndFlush(horario);
        area.setNombre("Otra área");
        areas.saveAndFlush(area);
        empleado.setActivo(false);
        empleados.saveAndFlush(empleado);
        mvc.perform(get("/asistencias/editar/" + anterior.getIdAsistencia()).session(sesion))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(empleado.getDni())));
        mvc.perform(post("/asistencias/guardar").session(sesion).with(csrf())
                .param("idAsistencia", anterior.getIdAsistencia().toString()).param("version", anterior.getVersion().toString())
                .param("idEmpleado", empleado.getIdEmpleado().toString()).param("fecha", HOY.toString())
                .param("horaEntrada", "08:00").param("estado", "PRESENTE").param("observacion", "Corrección"))
                .andExpect(redirectedUrl("/asistencias"));
        Asistencia guardada = asistencias.findById(anterior.getIdAsistencia()).orElseThrow();
        assertThat(guardada.getEstado()).isEqualTo(EstadoAsistencia.PRESENTE);
        assertThat(guardada.getAreaRegistrada()).isEqualTo("Sistemas");
        assertThat(guardada.getEntradaProgramada()).isEqualTo(LocalTime.of(8, 0));
        mvc.perform(get("/reportes/mensual/csv").session(sesion).param("mes", "2026-11"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"Sistemas\"")));
    }

    @Test
    void toleranciaQueCruzaMedianocheAceptaEntradaPuntual() {
        assertThat(ReglasAsistencia.calcularEstado(LocalTime.of(23, 0), LocalTime.of(23, 0), 120))
                .isEqualTo(EstadoAsistencia.PRESENTE);
    }

    @Test
    void csvNeutralizaFormulasYConservaComillas() {
        assertThat(FormatoCsv.celda("=1+1")).isEqualTo("\"\t=1+1\"");
        assertThat(FormatoCsv.celda("texto;\"cita\"")).isEqualTo("\"texto;\"\"cita\"\"\"");
        assertThat(FormatoCsv.celda("  +SUM(1;1)")).startsWith("\"\t");
    }

    @Test
    void asistenciaAnteriorAlIngresoSeRechaza() throws Exception {
        mvc.perform(post("/asistencias/guardar").session(sesion).with(csrf())
                .param("idEmpleado", empleado.getIdEmpleado().toString()).param("fecha", empleado.getFechaIngreso().minusDays(1).toString())
                .param("horaEntrada", "08:00").param("estado", "PRESENTE"))
                .andExpect(view().name("asistencias/formulario"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("anterior al ingreso")));
        assertThat(asistencias.count()).isZero();
    }

    @Test
    void formularioObsoletoNoSobrescribeDatos() throws Exception {
        Long viejaVersion = area.getVersion();
        area.setDescripcion("Cambio de otra sesión");
        area = areas.saveAndFlush(area);
        mvc.perform(post("/areas/guardar").session(sesion).with(csrf()).param("idArea", area.getIdArea().toString())
                .param("version", viejaVersion.toString()).param("nombre", area.getNombre()).param("descripcion", "Obsoleto"))
                .andExpect(redirectedUrl("/areas")).andExpect(flash().attributeExists("mensajeError"));
        assertThat(areas.findById(area.getIdArea()).orElseThrow().getDescripcion()).isEqualTo("Cambio de otra sesión");
    }

    @Test
    void relojPublicoUsaServidorYSegundos() throws Exception {
        mvc.perform(get("/marcacion")).andExpect(model().attribute("zonaHoraria", "America/Lima"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(Long.toString(Instant.parse("2026-11-18T15:00:31Z").toEpochMilli()))));
        Asistencia entrada = registro();
        entrada.setHoraEntrada(LocalTime.of(10, 0, 1));
        asistencias.saveAndFlush(entrada);
        mvc.perform(post("/marcacion").with(csrf()).param("tipo", "SALIDA").param("dni", empleado.getDni()))
                .andExpect(flash().attributeExists("mensajeExito"));
        assertThat(asistencias.findAll().getFirst().getHoraSalida()).isEqualTo(LocalTime.of(10, 0, 31));
    }

    @Test
    void csrfSigueProtegiendoMutaciones() throws Exception {
        mvc.perform(post("/areas/cambiar-estado/" + area.getIdArea()).session(sesion)).andExpect(status().isForbidden());
        assertThat(areas.findById(area.getIdArea()).orElseThrow().getActivo()).isTrue();
    }

    @Test
    void pantallasCompartenNavegacionYRecursosAccesibles() throws Exception {
        Asistencia asistencia = registro();
        Usuario otro = cuenta("otroAdmin");
        for (String ruta : List.of("/panel", "/areas", "/areas/nueva", "/areas/editar/" + area.getIdArea(),
                "/horarios", "/horarios/nuevo", "/horarios/editar/" + horario.getIdHorario(),
                "/empleados", "/empleados/nuevo", "/empleados/editar/" + empleado.getIdEmpleado(),
                "/asistencias", "/asistencias/nueva", "/asistencias/editar/" + asistencia.getIdAsistencia(),
                "/usuarios", "/usuarios/nuevo", "/usuarios/restablecer-contrasena/" + otro.getIdUsuario(),
                "/reportes/mensual", "/auditorias", "/cuenta/cambiar-contrasena")) {
            mvc.perform(get(ruta).session(sesion)).andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("/css/asistencia.css")))
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("Navegación principal")));
        }
        for (String recurso : List.of("/css/asistencia.css", "/js/asistencia.js",
                "/css/fonts/inter-400.ttf", "/css/fonts/material-symbols.ttf")) {
            mvc.perform(get(recurso)).andExpect(status().isOk());
        }
    }

    @Test
    void entradaPrincipalLlevaALaMarcacionPublica() throws Exception {
        mvc.perform(get("/")).andExpect(redirectedUrl("/marcacion"));
        mvc.perform(get("/marcacion")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("DNI del empleado")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Acceso de administradores")));
    }

    @Test
    void panelExigeAutenticacionYElLoginConduceAlPanel() throws Exception {
        mvc.perform(get("/panel")).andExpect(redirectedUrl("/login"));
        mvc.perform(formLogin().user("admin").password(CLAVE)).andExpect(redirectedUrl("/panel"));
    }

    @Test
    void registrarDesdeElPanelRegresaAlPanel() throws Exception {
        mvc.perform(post("/asistencias/guardar").session(sesion).with(csrf())
                .param("idEmpleado", empleado.getIdEmpleado().toString()).param("fecha", HOY.toString())
                .param("horaEntrada", "08:00").param("estado", "PRESENTE").param("origen", "panel"))
                .andExpect(redirectedUrl("/panel"));
    }

    @Test
    void repetirEntradaNoRegistraSalidaNiDuplicaAuditoria() throws Exception {
        mvc.perform(post("/marcacion").with(csrf()).param("tipo", "ENTRADA").param("dni", empleado.getDni()))
                .andExpect(flash().attributeExists("mensajeExito"));
        RelojPrueba.instante.set(Instant.parse("2026-11-18T15:00:33Z"));
        mvc.perform(post("/marcacion").with(csrf()).param("tipo", "ENTRADA").param("dni", empleado.getDni()))
                .andExpect(flash().attributeExists("mensajeExito"));
        assertThat(asistencias.count()).isEqualTo(1);
        assertThat(asistencias.findAll().getFirst().getHoraEntrada()).isEqualTo(LocalTime.of(10,0,31));
        assertThat(asistencias.findAll().getFirst().getHoraSalida()).isNull();
        assertThat(auditorias.findAll().stream().filter(a -> a.getAccion().equals("ENTRADA REGISTRADA"))).hasSize(1);
    }

    @Test
    void salidaExplicitaYReintentoConservanLaHoraOriginal() throws Exception {
        registro();
        mvc.perform(post("/marcacion").with(csrf()).param("tipo", "SALIDA").param("dni", empleado.getDni()))
                .andExpect(flash().attributeExists("mensajeExito"));
        RelojPrueba.instante.set(Instant.parse("2026-11-18T15:01:00Z"));
        mvc.perform(post("/marcacion").with(csrf()).param("tipo", "SALIDA").param("dni", empleado.getDni()))
                .andExpect(flash().attributeExists("mensajeError"));
        assertThat(asistencias.findAll().getFirst().getHoraSalida()).isEqualTo(LocalTime.of(10,0,31));
        assertThat(auditorias.findAll().stream().filter(a -> a.getAccion().equals("SALIDA REGISTRADA"))).hasSize(1);
    }

    @Test
    void salidaSinEntradaYOperacionAusenteNoCreanMarcaciones() throws Exception {
        mvc.perform(post("/marcacion").with(csrf()).param("tipo", "SALIDA").param("dni", empleado.getDni()))
                .andExpect(flash().attributeExists("mensajeError"));
        mvc.perform(post("/marcacion").with(csrf()).param("dni", empleado.getDni()))
                .andExpect(flash().attributeExists("mensajeError"));
        mvc.perform(post("/marcacion").with(csrf()).param("tipo", "OTRO").param("dni", empleado.getDni()))
                .andExpect(flash().attributeExists("mensajeError"));
        assertThat(asistencias.count()).isZero();
    }

    @Test
    void edicionesSinVersionSeRechazanEnLosCuatroModulos() throws Exception {
        Asistencia anterior = registro();
        long eventos = auditorias.count();
        mvc.perform(post("/areas/guardar").session(sesion).with(csrf())
                .param("idArea",area.getIdArea().toString()).param("nombre","Sobrescrito").param("descripcion","Cambio"))
                .andExpect(redirectedUrl("/areas")).andExpect(flash().attributeExists("mensajeError"));
        mvc.perform(post("/horarios/guardar").session(sesion).with(csrf())
                .param("idHorario",horario.getIdHorario().toString()).param("nombre","Sobrescrito")
                .param("horaEntrada","08:00").param("horaSalida","17:00").param("toleranciaMinutos","10"))
                .andExpect(redirectedUrl("/horarios")).andExpect(flash().attributeExists("mensajeError"));
        mvc.perform(post("/empleados/guardar").session(sesion).with(csrf())
                .param("idEmpleado",empleado.getIdEmpleado().toString()).param("nombres","Sobrescrito"))
                .andExpect(redirectedUrl("/empleados")).andExpect(flash().attributeExists("mensajeError"));
        mvc.perform(post("/asistencias/guardar").session(sesion).with(csrf())
                .param("idAsistencia",anterior.getIdAsistencia().toString()).param("idEmpleado",empleado.getIdEmpleado().toString())
                .param("fecha", HOY.toString()).param("horaEntrada","09:00").param("estado","PRESENTE"))
                .andExpect(redirectedUrl("/asistencias")).andExpect(flash().attributeExists("mensajeError"));
        assertThat(areas.findById(area.getIdArea()).orElseThrow().getNombre()).isEqualTo("Sistemas");
        assertThat(horarios.findById(horario.getIdHorario()).orElseThrow().getNombre()).isEqualTo("Administrativo");
        assertThat(empleados.findById(empleado.getIdEmpleado()).orElseThrow().getNombres()).isEqualTo("Nombre");
        assertThat(asistencias.findById(anterior.getIdAsistencia()).orElseThrow().getHoraEntrada()).isEqualTo(LocalTime.of(8,0));
        assertThat(auditorias.count()).isEqualTo(eventos);
    }

    @Test
    void versionVigentePermiteEditarArea() throws Exception {
        mvc.perform(post("/areas/guardar").session(sesion).with(csrf())
                .param("idArea",area.getIdArea().toString()).param("version",area.getVersion().toString())
                .param("nombre","Nombre corregido").param("descripcion","Cambio permitido"))
                .andExpect(redirectedUrl("/areas")).andExpect(flash().attributeExists("mensajeExito"));
        assertThat(areas.findById(area.getIdArea()).orElseThrow().getNombre()).isEqualTo("Nombre corregido");
    }

    void prepararHistorial() {
        for (int i=0;i<23;i++) {
            Asistencia asistencia = new Asistencia();
            asistencia.setEmpleado(empleado);
            asistencia.setFecha(HOY.minusDays(i));
            asistencia.setHoraEntrada(LocalTime.of(i % 2 == 0 ? 8 : 9,0));
            asistencia.setEstado(i % 2 == 0 ? EstadoAsistencia.PRESENTE : EstadoAsistencia.TARDANZA);
            asistencia.capturarAsignacion(empleado);
            asistencias.saveAndFlush(asistencia);
        }
    }

    @Test
    void historialPaginaConTotalesGlobalesYOrdenEstable() throws Exception {
        prepararHistorial();
        var primera=mvc.perform(get("/asistencias").session(sesion))
                .andExpect(status().isOk()).andExpect(model().attribute("totalAsistencias",23L))
                .andExpect(model().attribute("totalPresentes",12L)).andExpect(model().attribute("totalTardanzas",11L))
                .andExpect(model().attribute("haySiguiente",true)).andReturn().getModelAndView();
        var filas=(List<Asistencia>)primera.getModel().get("asistencias");
        assertThat(filas).hasSize(20);
        assertThat(filas.getFirst().getFecha()).isEqualTo(HOY);
        assertThat(filas.getLast().getFecha()).isEqualTo(HOY.minusDays(19));
        var segunda=mvc.perform(get("/asistencias").session(sesion).param("pagina","1"))
                .andExpect(status().isOk()).andExpect(model().attribute("totalAsistencias",23L))
                .andExpect(model().attribute("hayAnterior",true)).andExpect(model().attribute("haySiguiente",false))
                .andReturn().getModelAndView();
        assertThat((List<?>)segunda.getModel().get("asistencias")).hasSize(3);
    }

    @Test
    void historialConservaFiltrosEnEnlacesYResumen() throws Exception {
        prepararHistorial();
        String id=empleado.getIdEmpleado().toString();
        mvc.perform(get("/asistencias").session(sesion).param("idEmpleado",id))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("idEmpleado="+id)));
        mvc.perform(get("/asistencias").session(sesion).param("idEmpleado",id).param("fecha",HOY.toString()))
                .andExpect(status().isOk()).andExpect(model().attribute("totalAsistencias",1L))
                .andExpect(model().attribute("totalPresentes",1L)).andExpect(model().attribute("totalTardanzas",0L));
        mvc.perform(get("/asistencias").session(sesion).param("idEmpleado","999999"))
                .andExpect(status().isOk()).andExpect(model().attribute("totalAsistencias",0L))
                .andExpect(model().attribute("totalPresentes",0L));
    }

    @Test
    void historialControlaPaginasFueraDeRangoYListaVacia() throws Exception {
        mvc.perform(get("/asistencias").session(sesion).param("pagina","-2"))
                .andExpect(status().isOk()).andExpect(model().attribute("paginaActual",0));
        prepararHistorial();
        mvc.perform(get("/asistencias").session(sesion).param("pagina","999999"))
                .andExpect(status().isOk()).andExpect(model().attribute("paginaActual",1));
        mvc.perform(get("/asistencias").session(sesion).param("pagina","-1"))
                .andExpect(status().isOk()).andExpect(model().attribute("paginaActual",0));
    }


    @Test
    void servicioRevierteEntradaCuandoFallaAuditoria() {
        long eventos=auditorias.count();
        doThrow(new IllegalStateException("Fallo simulado de auditoría"))
                .when(auditoria).registrar(anyString(),eq("ENTRADA REGISTRADA"),anyString());
        assertThatThrownBy(() -> marcaciones.registrar(empleado.getDni(),"ENTRADA","admin"))
                .hasMessage("Fallo simulado de auditoría");
        assertThat(asistencias.count()).isZero();
        assertThat(auditorias.count()).isEqualTo(eventos);
    }

    @Test
    void servicioRevierteSalidaCuandoFallaAuditoria() {
        var anterior=registro();
        doThrow(new IllegalStateException("Fallo simulado de auditoría"))
                .when(auditoria).registrar(anyString(),eq("SALIDA REGISTRADA"),anyString());
        assertThatThrownBy(() -> marcaciones.registrar(empleado.getDni(),"SALIDA","admin"))
                .hasMessage("Fallo simulado de auditoría");
        assertThat(asistencias.findById(anterior.getIdAsistencia()).orElseThrow().getHoraSalida()).isNull();
    }

}
