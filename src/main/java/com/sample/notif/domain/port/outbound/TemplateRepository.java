package com.sample.notif.domain.port.outbound;

import com.sample.notif.domain.aggregate.template.TemplateAggregate;
import com.sample.notif.domain.aggregate.template.TemplateId;
import com.sample.notif.domain.shared.enums.NotificationChannel;

import java.util.List;
import java.util.Optional;

/**
 * Repository Port for Template Aggregate.
 * Defines the contract for template persistence operations.
 */
public interface TemplateRepository {
    
    /**
     * Save a template aggregate.
     * @param template The aggregate to save
     * @return The saved aggregate
     */
    TemplateAggregate save(TemplateAggregate template);
    
    /**
     * Find a template by its ID.
     * @param id The template ID
     * @return Optional containing the aggregate if found
     */
    Optional<TemplateAggregate> findById(TemplateId id);
    
    /**
     * Find a template by name.
     * @param name The template name
     * @return Optional containing the aggregate if found
     */
    Optional<TemplateAggregate> findByName(String name);
    
    /**
     * Find a template by name, channel, and locale.
     * @param name The template name
     * @param channel The notification channel
     * @param locale The locale
     * @return Optional containing the aggregate if found
     */
    Optional<TemplateAggregate> findByNameAndChannelAndLocale(
        String name, 
        NotificationChannel channel, 
        String locale
    );
    
    /**
     * Find all active templates.
     * @return List of active templates
     */
    List<TemplateAggregate> findAllActive();
    
    /**
     * Find templates by channel.
     * @param channel The channel to filter by
     * @return List of matching templates
     */
    List<TemplateAggregate> findByChannel(NotificationChannel channel);
    
    /**
     * Delete a template.
     * @param id The template ID to delete
     */
    void deleteById(TemplateId id);
    
    /**
     * Check if a template exists by name and channel.
     * @param name The template name
     * @param channel The notification channel
     * @return true if exists
     */
    boolean existsByNameAndChannel(String name, NotificationChannel channel);
}
