package tapm.fin.config;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.Timer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tapm.fin.repository.ReviewRepository;

@Configuration
public class MetricsConfig {

    @Bean
    public ParsingMetrics parsingMetrics(MeterRegistry meterRegistry, ReviewRepository reviewRepository) {
        ParsingMetrics metrics = new ParsingMetrics(meterRegistry);
        
        // Регистрируем gauge для количества записей в БД
        Gauge.builder("review.records.total", reviewRepository, repo -> repo.count())
                .description("Total number of review records in database")
                .register(meterRegistry);
        
        return metrics;
    }

    public static class ParsingMetrics {
        private final MeterRegistry meterRegistry;
        private final Timer parsingDurationTimer;

        public ParsingMetrics(MeterRegistry meterRegistry) {
            this.meterRegistry = meterRegistry;
            this.parsingDurationTimer = Timer.builder("review.parsing.duration")
                    .description("Time taken to parse reviews from source")
                    .tag("operation", "parse")
                    .register(meterRegistry);
        }

        public Timer.Sample startParsingTimer() {
            return Timer.start();
        }

        public void recordParsingDuration(Timer.Sample sample, String marketplace) {
            Timer timer = Timer.builder("review.parsing.duration")
                    .description("Time taken to parse reviews from source")
                    .tag("operation", "parse")
                    .tag("marketplace", marketplace)
                    .register(meterRegistry);
            sample.stop(timer);
        }

        public void incrementSuccessfulParsing(String marketplace) {
            Counter.builder("review.parsing.success")
                    .description("Number of successful parsing operations")
                    .tag("status", "success")
                    .tag("marketplace", marketplace)
                    .register(meterRegistry)
                    .increment();
        }

        public void incrementFailedParsing(String marketplace, String errorType) {
            Counter.builder("review.parsing.failed")
                    .description("Number of failed parsing operations")
                    .tag("status", "failed")
                    .tag("marketplace", marketplace)
                    .tag("error", errorType)
                    .register(meterRegistry)
                    .increment();
        }

        public void incrementRecordsSaved(int count, String marketplace) {
            Counter.builder("review.records.saved")
                    .description("Number of review records saved to database")
                    .tag("operation", "save")
                    .tag("marketplace", marketplace)
                    .register(meterRegistry)
                    .increment(count);
        }
    }
}
