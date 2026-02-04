package com.sample.notif.domain.shared.event;

import java.time.Instant;

/**
 * Base interface for all domain events.
 * Domain events capture something that happened in the domain that domain experts care about.
 */
public interface DomainEvent {
    
    /**
     * Get the event type identifier.
     */
    String getEventType();
    
    /**
     * Get the aggregate ID this event belongs to.
     */
    String getAggregateId();
    
    /**
     * Get when the event occurred.
     */
    Instant occurredAt();
}
