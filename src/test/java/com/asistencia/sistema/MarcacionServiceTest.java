package com.asistencia.sistema;

import com.asistencia.sistema.model.*;
import com.asistencia.sistema.repository.*;
import com.asistencia.sistema.service.*;
import java.time.*;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MarcacionServiceTest {
    @Mock EmpleadoRepository empleados;
    @Mock AsistenciaRepository asistencias;
    @Mock AuditoriaService auditoria;
    MarcacionService servicio;
    Empleado empleado;
    Horario horario;
    final LocalDate hoy = LocalDate.of(2026,11,18);

    @BeforeEach
    void preparar() {
        servicio = new MarcacionService(Clock.fixed(Instant.parse("2026-11-18T15:00:31Z"),
                ZoneId.of("America/Lima")), empleados, asistencias, auditoria);
        horario = new Horario(); horario.setNombre("Diurno");
        horario.setHoraEntrada(LocalTime.of(8,0)); horario.setHoraSalida(LocalTime.of(17,0));
        horario.setToleranciaMinutos(10);
        empleado = new Empleado(); empleado.setIdEmpleado(7L); empleado.setDni("12345678");
        empleado.setNombres("Nombre"); empleado.setApellidos("Apellido");
        empleado.setHorario(horario); empleado.setArea(new Area("Sistemas","Demo"));
    }

    void disponible() { when(empleados.findByDniAndActivoTrue("12345678")).thenReturn(Optional.of(empleado)); }
    void guardar() {
        when(asistencias.saveAndFlush(any(Asistencia.class))).thenAnswer(invocacion -> {
            Asistencia a=invocacion.getArgument(0); a.setIdAsistencia(12L); return a;
        });
    }
    Asistencia entrada() {
        var a=new Asistencia(); a.setEmpleado(empleado); a.setFecha(hoy);
        a.setHoraEntrada(LocalTime.of(8,0)); a.setEstado(EstadoAsistencia.PRESENTE);
        a.capturarAsignacion(empleado);
        when(asistencias.findByEmpleado_IdEmpleadoAndFecha(7L,hoy)).thenReturn(Optional.of(a));
        return a;
    }

    @Test
    void tipoAusenteSeRechazaSinConsultarNiGuardar() {
        assertThat(servicio.registrar("12345678",null,null).exitosa()).isFalse();
        verifyNoInteractions(empleados,asistencias,auditoria);
    }

    @Test
    void dniInvalidoSeEnmascaraEnAuditoria() {
        assertThat(servicio.registrar("123456789","ENTRADA",null).exitosa()).isFalse();
        verify(auditoria).registrar(eq("SISTEMA"),eq("MARCACIÓN RECHAZADA"),argThat(d -> d.contains("****6789") && !d.contains("123456789")));
        verifyNoInteractions(empleados,asistencias);
    }

    @Test
    void empleadoInexistenteSeRechaza() {
        assertThat(servicio.registrar("12345678","ENTRADA","admin").exitosa()).isFalse();
        verifyNoInteractions(asistencias);
        verify(auditoria).registrar(eq("admin"),eq("MARCACIÓN RECHAZADA"),anyString());
    }

    @Test
    void horarioInactivoSeRechazaAntesDeConsultarAsistencias() {
        disponible(); horario.setActivo(false);
        assertThat(servicio.registrar("12345678","ENTRADA",null).mensaje()).contains("inactivo");
        verifyNoInteractions(asistencias);
    }

    @Test
    void ausenciaDeHorarioSeRechaza() {
        disponible(); empleado.setHorario(null);
        assertThat(servicio.registrar("12345678","ENTRADA",null).exitosa()).isFalse();
        verifyNoInteractions(asistencias);
    }

    @Test
    void entradaConservaAsignacionClasificaYRegistraAuditoria() {
        disponible(); guardar();
        var resultado=servicio.registrar(" 12345678 ","ENTRADA"," admin\r\n ");
        assertThat(resultado.exitosa()).isTrue();
        var orden=inOrder(asistencias,auditoria);
        orden.verify(asistencias).findByEmpleado_IdEmpleadoAndFecha(7L,hoy);
        orden.verify(asistencias).saveAndFlush(argThat(a -> a.getEstado()==EstadoAsistencia.TARDANZA
                && a.getFecha().equals(hoy) && a.getHoraEntrada().equals(LocalTime.of(10,0,31))
                && a.getHoraSalida()==null && a.getAreaRegistrada().equals("Sistemas")));
        orden.verify(auditoria).registrar(eq("admin"),eq("ENTRADA REGISTRADA"),argThat(d ->
                d.contains("Nombre Apellido (ID 7)") && d.contains("18/11/2026") && d.contains("asistencia ID: 12")));
    }

    @Test
    void repetirEntradaNoGuardaNiAuditaOtroEvento() {
        disponible(); entrada();
        var resultado=servicio.registrar("12345678","ENTRADA",null);
        assertThat(resultado.exitosa()).isTrue(); assertThat(resultado.mensaje()).contains("ya está registrada");
        verify(asistencias,never()).saveAndFlush(any()); verifyNoInteractions(auditoria);
    }

    @Test
    void salidaSinEntradaSeRechazaSinCrearRegistro() {
        disponible();
        assertThat(servicio.registrar("12345678","SALIDA",null).exitosa()).isFalse();
        verify(asistencias,never()).saveAndFlush(any());
    }

    @Test
    void salidaActualizaRegistroYGeneraAuditoria() {
        disponible(); var a=entrada(); guardar();
        assertThat(servicio.registrar("12345678","SALIDA",null).exitosa()).isTrue();
        assertThat(a.getHoraSalida()).isEqualTo(LocalTime.of(10,0,31));
        verify(auditoria).registrar(eq("SISTEMA"),eq("SALIDA REGISTRADA"),contains("salida: 10:00:31"));
    }

    @Test
    void salidaAnteriorALaEntradaNoSeGuarda() {
        disponible(); var a=entrada(); a.setHoraEntrada(LocalTime.of(11,0));
        assertThat(servicio.registrar("12345678","SALIDA",null).exitosa()).isFalse();
        assertThat(a.getHoraSalida()).isNull(); verify(asistencias,never()).saveAndFlush(any());
    }

    @Test
    void faltaYJustificacionNoSeConviertenEnEntrada() {
        disponible(); var a=entrada(); a.setHoraEntrada(null);
        for (var estado : new EstadoAsistencia[]{EstadoAsistencia.FALTA,EstadoAsistencia.JUSTIFICADO}) {
            a.setEstado(estado);
            assertThat(servicio.registrar("12345678","ENTRADA",null).exitosa()).isFalse();
            assertThat(a.getEstado()).isEqualTo(estado);
        }
        verify(asistencias,never()).saveAndFlush(any());
    }
}
