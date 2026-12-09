package com.asistencia.sistema.service;

public final class FormatoCsv {
    private FormatoCsv() { }

    public static String celda(String valor) {
        String texto = valor == null ? "" : valor.replace("\r", " ").replace("\n", " ");
        String inicio = texto.stripLeading();
        if (!inicio.isEmpty() && "=+-@\t＝＋－＠".indexOf(inicio.charAt(0)) >= 0) {
            texto = "\t" + texto;
        }
        return "\"" + texto.replace("\"", "\"\"") + "\"";
    }
}
