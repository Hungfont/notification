package com.sample.notif.domain.port.outbound;

import com.sample.notif.domain.shared.event.DomainEvent;

import java.util.List;

/**
 * Port for publishing domain events.
 * This is a secondary/driven port in hexagonal architecture.
 */
public interface DomainEventPublisher {
    
    /**
     * Publish a single domain event.
     * @param event The event to publish
     */
    void publish(DomainEvent event);
    
    /**
     * Publish multiple domain events.
     * @param events The events to publish
     */
    void publishAll(List<DomainEvent> events);
}
