package co.handeress.campana;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lo que dice WhatsApp ("Hoy", "Ayer", "martes", "28 de diciembre de 2026", "7:37 a. m.") en fecha y hora de verdad. Lo que no se entiende queda vacío. */
final class Fechas {
    private static final String[] MES = {"ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"}, MONTH = {"jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec"};
    private static final String[] DIA = {"lunes", "martes", "miercoles", "jueves", "viernes", "sabado", "domingo"}, DAY = {"monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"};
    static String plano(String s) { return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").replaceAll("[\\u200e\\u200f\\u202a-\\u202e]", "").replaceAll("[\\u00a0\\u202f\\s]+", " ").trim().toLowerCase(java.util.Locale.ROOT); }
    static String dia(String t, LocalDate hoy) {
        String s = plano(t); if (s.equals("hoy") || s.equals("today")) return hoy.toString(); if (s.equals("ayer") || s.equals("yesterday")) return hoy.minusDays(1).toString();
        for (int i = 0; i < 7; i++) if (s.equals(DIA[i]) || s.equals(DAY[i])) { int d = hoy.getDayOfWeek().getValue() - (i + 1); return hoy.minusDays(d <= 0 ? d + 7 : d).toString(); }
        try {
            Matcher m = Pattern.compile("(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{2,4})").matcher(s);
            if (m.matches()) { int y = Integer.parseInt(m.group(3)); return LocalDate.of(y < 100 ? 2000 + y : y, Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1))).toString(); }
            m = Pattern.compile("(\\d{1,2}) (?:de )?([a-z]{3})[a-z]*\\.?(?: (?:de )?(\\d{4}))?").matcher(s); if (m.matches()) return arma(m.group(1), m.group(2), m.group(3), hoy);
            m = Pattern.compile("([a-z]{3})[a-z]* (\\d{1,2})(?:, (\\d{4}))?").matcher(s); if (m.matches()) return arma(m.group(2), m.group(1), m.group(3), hoy);
        } catch (RuntimeException e) { /* no es una fecha */ }
        return "";
    }
    private static String arma(String d, String mes, String y, LocalDate hoy) {
        for (int i = 0; i < 12; i++) if (mes.equals(MES[i]) || mes.equals(MONTH[i])) { LocalDate f = LocalDate.of(y == null ? hoy.getYear() : Integer.parseInt(y), i + 1, Integer.parseInt(d)); return (y == null && f.isAfter(hoy) ? f.minusYears(1) : f).toString(); }
        return "";
    }
    /** "7:37 p. m." → "19:37". */
    static String hora(String t) {
        Matcher m = Pattern.compile("(\\d{1,2}):(\\d{2})(?: ?([ap])\\.? ?m\\.?)?").matcher(plano(t)); if (!m.find()) return "";
        int h = Integer.parseInt(m.group(1)); if (m.group(3) != null) h = h % 12 + (m.group(3).equals("p") ? 12 : 0); return h > 23 ? "" : String.format(java.util.Locale.ROOT, "%02d:%s", h, m.group(2));
    }
    static LocalDateTime junta(String dia, String hora) { try { return LocalDateTime.of(LocalDate.parse(dia), LocalTime.parse(hora)); } catch (RuntimeException e) { return null; } }

    /** Dígitos del número si el título del chat es un número; si es un nombre o un usuario, vacío. */
    static String numero(String titulo) { String s = plano(titulo); if (!s.matches("\\+?[\\d ()\\-.]+")) return ""; String d = s.replaceAll("\\D", ""); return d.length() >= 8 && d.length() <= 15 ? d : ""; }
    static String id(String titulo) { String n = numero(titulo); return n.isEmpty() ? "n:" + plano(titulo) : "t:" + n; }
}
