package com.sample.notif.infrastructure.adapter.outbound.messaging;

import com.sample.notif.domain.port.outbound.DomainEventPublisher;
import com.sample.notif.domain.shared.event.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Spring implementation of DomainEventPublisher.
 * Publishes domain events using Spring's ApplicationEventPublisher.
 */
@Component
public class SpringDomainEventPublisher implements DomainEventPublisher {
    
    private static final Logger log = LoggerFactory.getLogger(SpringDomainEventPublisher.class);
    
    private final ApplicationEventPublisher eventPublisher;
    
    public SpringDomainEventPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }
    
    @Override
    public void publish(DomainEvent event) {
        log.debug("Publishing domain event: {} for aggregate: {}", 
            event.getClass().getSimpleName(), event.getAggregateId());
        
        try {
            eventPublisher.publishEvent(event);
        } catch (Exception e) {
            log.error("Failed to publish domain event: {}", event.getClass().getSimpleName(), e);
            throw e;
        }
    }
    
    @Override
    public void publishAll(List<DomainEvent> events) {
        if (events == null || events.isEmpty()) {
            return;
        }
        
        log.debug("Publishing {} domain events", events.size());
        events.forEach(this::publish);
    }
}

