package com.sample.notif.infrastructure.config;

import com.sample.notif.application.service.NotificationOrchestrator;
import com.sample.notif.domain.port.outbound.*;
import com.sample.notif.domain.service.NotificationDomainService;
import com.sample.notif.domain.validation.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.List;
import java.util.concurrent.Executor;

/**
 * Main application configuration.
 * Configures beans, thread pools, and other infrastructure concerns.
 */
@Configuration
@EnableAsync
@EnableScheduling
public class ApplicationConfig {
    
    /**
     * Domain service bean configured with infrastructure dependencies.
     */
    @Bean
    public NotificationDomainService notificationDomainService(
            RateLimiterPort rateLimiter,
            TemplateRendererPort templateRenderer
    ) {
        return new NotificationDomainService(rateLimiter, templateRenderer);
    }
    
    /**
     * Validator chain with Chain of Responsibility pattern.
     */
    @Bean
    public ValidatorChain validatorChain() {
        return ValidatorChain.builder()
            .addValidator(new RequiredFieldsValidator())
            .addValidator(new RecipientFormatValidator())
            .addValidator(new ContentLengthValidator())
            .addValidator(new ScheduleValidator())
            .build();
    }
    
    /**
     * Composite config repository with Strategy pattern.
     */
    @Bean
    public ConfigRepository configRepository(Environment environment) {
        return CompositeConfigRepository.builder()
            .addRepository(new PropertiesConfigRepository(environment, 100))
            // Add DatabaseConfigRepository and VaultConfigRepository as needed
            .build();
    }
    
    /**
     * Notification orchestrator - central workflow coordinator.
     */
    @Bean
    public NotificationOrchestrator notificationOrchestrator(
            NotificationRepository notificationRepository,
            NotificationSenderFactory senderFactory,
            RateLimiterPort rateLimiter,
            TemplateRendererPort templateRenderer,
            DomainEventPublisher eventPublisher,
            ValidatorChain validatorChain
    ) {
        return new NotificationOrchestrator(
            notificationRepository,
            senderFactory,
            rateLimiter,
            templateRenderer,
            eventPublisher,
            validatorChain
        );
    }
    
    /**
     * Async executor for background tasks.
     */
    @Bean(name = "notificationExecutor")
    public Executor notificationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(20);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("notif-async-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
    
    /**
     * Executor for event processing.
     */
    @Bean(name = "eventExecutor")
    public Executor eventExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("notif-event-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
}
