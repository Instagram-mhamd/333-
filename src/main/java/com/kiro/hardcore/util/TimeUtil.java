package com.kiro.hardcore.util;

public final class TimeUtil {

    private TimeUtil() {
    }

    public static String formatDuration(long millis) {
        long totalSeconds = Math.max(0L, (millis + 999L) / 1000L);
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        return String.format("%02dh %02dm %02ds", hours, minutes, seconds);
    }
}
