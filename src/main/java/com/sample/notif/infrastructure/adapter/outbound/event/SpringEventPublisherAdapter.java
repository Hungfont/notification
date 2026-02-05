package com.sample.notif.infrastructure.adapter.outbound.event;

import com.sample.notif.domain.port.outbound.DomainEventPublisher;
import com.sample.notif.domain.shared.event.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Spring adapter implementing DomainEventPublisher.
 * Uses Spring's ApplicationEventPublisher for event dispatch.
 * 
 * Hexagonal Architecture:
 * - Implements domain port (DomainEventPublisher)
 * - Encapsulates infrastructure detail (ApplicationEventPublisher)
 */
@Component
public class SpringEventPublisherAdapter implements DomainEventPublisher {
    
    private static final Logger log = LoggerFactory.getLogger(SpringEventPublisherAdapter.class);
    
    private final ApplicationEventPublisher applicationEventPublisher;
    
    public SpringEventPublisherAdapter(ApplicationEventPublisher applicationEventPublisher) {
        this.applicationEventPublisher = applicationEventPublisher;
        log.info("Spring event publisher adapter initialized");
    }
    
    @Override
    public void publish(DomainEvent event) {
        log.debug("Publishing domain event: {}", event.getClass().getSimpleName());
        applicationEventPublisher.publishEvent(event);
    }
    
    @Override
    public void publishAll(List<DomainEvent> events) {
        log.debug("Publishing {} domain events", events.size());
        events.forEach(this::publish);
    }
}
