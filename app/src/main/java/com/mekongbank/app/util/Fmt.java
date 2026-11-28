package com.mekongbank.app.util;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class Fmt {
    private Fmt() {}

    private static final NumberFormat NF = NumberFormat.getInstance(new Locale("vi", "VN"));

    public static String vnd(long v) { return NF.format(v) + " ₫"; }

    public static String signed(long v) { return (v >= 0 ? "+ " : "− ") + NF.format(Math.abs(v)) + " ₫"; }

    /** Keeps digits only; returns 0 for empty/invalid input. */
    public static long parse(CharSequence s) {
        if (s == null) return 0;
        String d = s.toString().replaceAll("[^0-9]", "");
        if (d.isEmpty()) return 0;
        try { return Long.parseLong(d); } catch (NumberFormatException e) { return 0; }
    }

    public static String spellVnd(long n) {
        if (n <= 0) return "Zero dong";
        if (n < 1000) return n + " dong";
        if (n < 1000000) return (n / 1000) + " thousand dong";
        if (n < 1000000000) return (n / 1000000) + " million dong";
        return (n / 1000000000) + " billion dong";
    }

    public static String dateTime(long ms) { return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date(ms)); }

    public static String date(long ms) { return new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date(ms)); }

    public static String initial(String name) {
        return (name == null || name.trim().isEmpty()) ? "?" : name.trim().substring(0, 1).toUpperCase(Locale.ROOT);
    }

    public static String firstName(String full) {
        if (full == null || full.trim().isEmpty()) return "";
        String t = full.trim();
        return t.substring(t.lastIndexOf(' ') + 1);
    }
}
