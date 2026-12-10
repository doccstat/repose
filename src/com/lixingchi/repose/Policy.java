package com.lixingchi.repose;

import java.time.*;

/** All deadlines are elapsed-realtime values; only calendar windows use wall time. */
public final class Policy {
    public static boolean inWindow(Settings c, Instant wall) {
        LocalDate day = wall.atZone(c.zone()).toLocalDate();
        return contains(c, day, wall) || contains(c, day.minusDays(1), wall);
    }
    private static boolean contains(Settings c, LocalDate day, Instant wall) {
        Instant start = day.atTime(LocalTime.parse(c.s("window_start"))).atZone(c.zone()).toInstant();
        return selectedDay(c, day) && !wall.isBefore(start) && wall.isBefore(ending(c, day));
    }
    private static Instant ending(Settings c, LocalDate day) {
        LocalTime start = LocalTime.parse(c.s("window_start")), end = LocalTime.parse(c.s("window_end"));
        return (end.isAfter(start) ? day : day.plusDays(1)).atTime(end).atZone(c.zone()).toInstant();
    }
    private static boolean selectedDay(Settings c, LocalDate day) {
        return ("," + c.s("window_days") + ",").contains("," + day.getDayOfWeek().getValue() + ",");
    }
    public static Instant nextOpening(Settings c, Instant wall) {
        LocalDate day = wall.atZone(c.zone()).toLocalDate();
        for (int i = 0; i <= 8; i++) {
            LocalDate d = day.plusDays(i);
            Instant start = d.atTime(LocalTime.parse(c.s("window_start"))).atZone(c.zone()).toInstant();
            if (selectedDay(c, d) && start.isAfter(wall) && start.isBefore(ending(c, d))) return start;
        }
        throw new IllegalStateException("invalid_window_days");
    }
    public static Instant skipThrough(Settings c, Instant wall) {
        LocalDate day = wall.atZone(c.zone()).toLocalDate();
        if (contains(c, day, wall)) return ending(c, day);
        if (contains(c, day.minusDays(1), wall)) return ending(c, day.minusDays(1));
        return ending(c, nextOpening(c, wall).atZone(c.zone()).toLocalDate());
    }
    static String occurrence(String rule, Settings c, long last, Instant wall) {
        String deadline = last + ":" + c.n(rule + "_minutes");
        return rule.equals("timed") ? deadline : deadline + ":" + skipThrough(c, wall).toEpochMilli();
    }
    static long next(String rule, Settings c, long last, long elapsed, Instant wall, boolean locked,
                     long snooze, long skip, String attempted) {
        if (last < 0 || !c.b(rule + "_enabled") || c.b(rule + "_wait_locked") && !locked) return Long.MAX_VALUE;
        long candidate = Math.max(elapsed, Math.max(last + c.n(rule + "_minutes") * 60000L, snooze));
        if (rule.equals("timed")) return occurrence(rule, c, last, wall).equals(attempted) ? Long.MAX_VALUE : candidate;
        candidate = Math.max(candidate, skip);
        Instant target = wall.plusMillis(candidate - elapsed);
        if (!inWindow(c, target)) target = nextOpening(c, target);
        if (occurrence(rule, c, last, target).equals(attempted)) target = nextOpening(c, target);
        return elapsed + (target.toEpochMilli() - wall.toEpochMilli());
    }
    public static boolean unlockAccepted(String scope, String authentication) {
        return scope.equals("any") || authentication.equals("credential")
                || scope.equals("authenticated") && authentication.equals("biometric");
    }
    public static boolean biometricAccepted(Settings c, String kind) {
        return c.s("fail_biometrics").equals("both") || c.s("fail_biometrics").equals(kind);
    }
    private Policy() { }
}
