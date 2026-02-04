package com.sample.notif.domain.aggregate.template;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Value Object representing template content with variable placeholders.
 * Supports variable extraction and validation.
 */
public record TemplateContent(
    String subjectTemplate,
    String bodyTemplate,
    String engine
) {
    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\$\\{([^}]+)\\}|\\{\\{([^}]+)\\}\\}");
    
    public TemplateContent {
        Objects.requireNonNull(bodyTemplate, "Body template cannot be null");
        if (bodyTemplate.isBlank()) {
            throw new IllegalArgumentException("Body template cannot be blank");
        }
        if (engine == null || engine.isBlank()) {
            engine = "thymeleaf";
        }
    }
    
    /**
     * Extract all variable names from the template.
     */
    public Set<String> extractVariables() {
        Set<String> variables = extractVariablesFrom(bodyTemplate);
        if (subjectTemplate != null) {
            variables.addAll(extractVariablesFrom(subjectTemplate));
        }
        return variables;
    }
    
    private Set<String> extractVariablesFrom(String template) {
        Matcher matcher = VARIABLE_PATTERN.matcher(template);
        return matcher.results()
            .map(result -> result.group(1) != null ? result.group(1) : result.group(2))
            .collect(Collectors.toSet());
    }
    
    /**
     * Validate that all required variables are provided.
     */
    public boolean validateVariables(Map<String, Object> variables) {
        Set<String> required = extractVariables();
        return variables != null && variables.keySet().containsAll(required);
    }
    
    /**
     * Get missing variables from the provided map.
     */
    public Set<String> getMissingVariables(Map<String, Object> variables) {
        Set<String> required = extractVariables();
        if (variables == null) {
            return required;
        }
        required.removeAll(variables.keySet());
        return required;
    }
    
    public boolean hasSubject() {
        return subjectTemplate != null && !subjectTemplate.isBlank();
    }
}
