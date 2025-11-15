package tapm.fin.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.scheduling.concurrent.CustomizableThreadFactory;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

@Configuration
public class AsyncConfig {

    @Bean(destroyMethod = "shutdown")
    public ExecutorService collectorExecutor(
            @Value("${collector.pool.size:8}") int poolSize) {
        return Executors.newFixedThreadPool(
                poolSize,
                new CustomizableThreadFactory("collector-pool-"));
    }

    @Bean(destroyMethod = "shutdown")
    public ScheduledExecutorService schedulerExecutor(
            @Value("${collector.scheduler.pool.size:2}") int poolSize) {
        return Executors.newScheduledThreadPool(
                poolSize,
                new CustomizableThreadFactory("collector-scheduler-"));
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    @Bean
    public WebClient.Builder webClientBuilder(
            @Value("${collector.webclient.timeout:10s}") Duration timeout) {
        HttpClient httpClient = HttpClient.create()
                .responseTimeout(timeout);

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .exchangeStrategies(ExchangeStrategies.builder()
                        .codecs(configurer -> configurer
                                .defaultCodecs()
                                .maxInMemorySize(2 * 1024 * 1024))
                        .build());
    }
}

