package kz.nciskve.nfr;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Раздел 7. Нефункциональные требования (доступность, производительность, масштабируемость,
 * совместимость, локализация RU/KZ, наблюдаемость и оповещения).
 */
public final class SlaMonitor {

    public static final double TARGET_AVAILABILITY_PERCENT = 99.5;
    public static final long TARGET_UI_RESPONSE_MS = 3000L;
    public static final Set<String> SUPPORTED_LOCALES = Set.of("ru-KZ", "kk-KZ");
    public static final Set<String> SUPPORTED_BROWSERS = Set.of("Chrome", "Edge", "Firefox", "Safari");

    public record MetricSample(Instant timestamp, String operation, long responseTimeMs, boolean success, String locale) {}

    private final List<MetricSample> samples = new ArrayList<>();
    private final List<String> alerts = new ArrayList<>();

    public synchronized void recordOperation(String operation, long responseTimeMs, boolean success, String locale) {
        samples.add(new MetricSample(Instant.now(), operation, responseTimeMs, success, locale));
        if (!success) {
            alerts.add("[ALERT][ERROR] Сбой операции '" + operation + "' (локализация=" + locale + ")");
        } else if (responseTimeMs > TARGET_UI_RESPONSE_MS) {
            alerts.add("[ALERT][PERF] Превышено целевое время отклика > " + TARGET_UI_RESPONSE_MS + " мс: "
                    + operation + " (" + responseTimeMs + " мс)");
        }
    }

    public synchronized double calculateAvailabilityPercent() {
        if (samples.isEmpty()) {
            return 100.0;
        }
        long okCount = samples.stream().filter(MetricSample::success).count();
        return (okCount * 100.0) / samples.size();
    }

    public synchronized double calculateAverageResponseMs() {
        return samples.stream().mapToLong(MetricSample::responseTimeMs).average().orElse(0.0);
    }

    public synchronized boolean isMeetingSla() {
        return calculateAvailabilityPercent() >= TARGET_AVAILABILITY_PERCENT
                && calculateAverageResponseMs() <= TARGET_UI_RESPONSE_MS;
    }

    public boolean isLocaleSupported(String locale) {
        return SUPPORTED_LOCALES.contains(locale);
    }

    public synchronized List<String> getAlerts() {
        return Collections.unmodifiableList(new ArrayList<>(alerts));
    }

    public synchronized List<MetricSample> getSamples() {
        return Collections.unmodifiableList(new ArrayList<>(samples));
    }
}
