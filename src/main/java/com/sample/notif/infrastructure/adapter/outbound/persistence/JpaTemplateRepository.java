package com.sample.notif.infrastructure.adapter.outbound.persistence;

import com.sample.notif.domain.aggregate.template.TemplateAggregate;
import com.sample.notif.domain.aggregate.template.TemplateContent;
import com.sample.notif.domain.aggregate.template.TemplateId;
import com.sample.notif.domain.port.outbound.TemplateRepository;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA implementation of TemplateRepository port.
 */
@Repository
public class JpaTemplateRepository implements TemplateRepository {
    
    private final TemplateJpaRepository jpaRepository;
    
    public JpaTemplateRepository(TemplateJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }
    
    @Override
    public TemplateAggregate save(TemplateAggregate template) {
        TemplateEntity entity = toEntity(template);
        TemplateEntity saved = jpaRepository.save(entity);
        return toDomain(saved);
    }
    
    @Override
    public Optional<TemplateAggregate> findById(TemplateId id) {
        return jpaRepository.findById(id.value()).map(this::toDomain);
    }
    
    @Override
    public Optional<TemplateAggregate> findByName(String name) {
        return jpaRepository.findByName(name).map(this::toDomain);
    }
    
    @Override
    public Optional<TemplateAggregate> findByNameAndChannelAndLocale(
            String name, 
            NotificationChannel channel, 
            String locale
    ) {
        return jpaRepository.findByNameAndChannelAndLocale(name, channel.name(), locale)
            .map(this::toDomain);
    }
    
    @Override
    public List<TemplateAggregate> findAllActive() {
        return jpaRepository.findByActiveTrue()
            .stream()
            .map(this::toDomain)
            .collect(Collectors.toList());
    }
    
    @Override
    public List<TemplateAggregate> findByChannel(NotificationChannel channel) {
        return jpaRepository.findByChannel(channel.name())
            .stream()
            .map(this::toDomain)
            .collect(Collectors.toList());
    }
    
    @Override
    public void deleteById(TemplateId id) {
        jpaRepository.deleteById(id.value());
    }
    
    @Override
    public boolean existsByNameAndChannel(String name, NotificationChannel channel) {
        return jpaRepository.existsByNameAndChannel(name, channel.name());
    }
    
    private TemplateEntity toEntity(TemplateAggregate aggregate) {
        return TemplateEntity.builder()
            .id(aggregate.getId().value())
            .name(aggregate.getName())
            .description(aggregate.getDescription())
            .channel(aggregate.getChannel().name())
            .subjectTemplate(aggregate.getContent().subjectTemplate())
            .bodyTemplate(aggregate.getContent().bodyTemplate())
            .locale(aggregate.getLocale())
            .engine(aggregate.getContent().engine())
            .active(aggregate.isActive())
            .version(aggregate.getVersion())
            .createdAt(aggregate.getCreatedAt())
            .updatedAt(aggregate.getUpdatedAt())
            .build();
    }
    
    private TemplateAggregate toDomain(TemplateEntity entity) {
        TemplateContent content = new TemplateContent(
            entity.getSubjectTemplate(),
            entity.getBodyTemplate(),
            entity.getEngine()
        );
        
        return TemplateAggregate.reconstitute(
            TemplateId.of(entity.getId()),
            entity.getName(),
            entity.getDescription(),
            content,
            NotificationChannel.valueOf(entity.getChannel()),
            entity.getLocale(),
            entity.isActive(),
            entity.getVersion(),
            entity.getCreatedAt(),
            entity.getUpdatedAt()
        );
    }
}

