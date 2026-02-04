package com.sample.notif.infrastructure.adapter.outbound.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA Repository for TemplateEntity.
 */
@Repository
public interface TemplateJpaRepository extends JpaRepository<TemplateEntity, String> {
    
    Optional<TemplateEntity> findByName(String name);
    
    Optional<TemplateEntity> findByNameAndChannelAndLocale(String name, String channel, String locale);
    
    List<TemplateEntity> findByActiveTrue();
    
    List<TemplateEntity> findByChannel(String channel);
    
    boolean existsByNameAndChannel(String name, String channel);
}

