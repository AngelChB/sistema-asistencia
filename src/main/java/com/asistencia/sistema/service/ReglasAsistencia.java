package com.asistencia.sistema.service;

import com.asistencia.sistema.model.EstadoAsistencia;
import java.time.LocalDate;
import java.time.LocalTime;

public final class ReglasAsistencia {
    private ReglasAsistencia() { }

    public static EstadoAsistencia calcularEstado(LocalTime entrada, LocalTime inicio, Integer tolerancia) {
        LocalDate dia = LocalDate.of(2000, 1, 1);
        var limite = dia.atTime(inicio).plusMinutes(tolerancia == null ? 0 : tolerancia);
        return dia.atTime(entrada).isAfter(limite)
                ? EstadoAsistencia.TARDANZA : EstadoAsistencia.PRESENTE;
    }
}
