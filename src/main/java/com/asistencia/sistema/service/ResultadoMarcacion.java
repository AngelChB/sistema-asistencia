package com.asistencia.sistema.service;

/** Resultado de negocio, independiente de formularios, sesiones y respuestas HTTP. */
public record ResultadoMarcacion(boolean exitosa, String mensaje) { }
