package daedalus.daedalusbet.model;

import java.time.Duration;
import java.time.LocalDateTime;

public enum MuteDuration {
    HOUR("1 час", Duration.ofHours(1)),
    DAY("24 часа", Duration.ofHours(24)),
    WEEK("7 дена", Duration.ofDays(7)),
    MONTH("30 дена", Duration.ofDays(30)),
    INDEFINITE("Неопределено", null);

    private final String label;
    private final Duration duration;

    MuteDuration(String label, Duration duration) {
        this.label = label;
        this.duration = duration;
    }

    public String getLabel() { return label; }

    /** null значи неопределено ограничување. */
    public LocalDateTime endsAt(LocalDateTime start) {
        return duration == null ? null : start.plus(duration);
    }
}
