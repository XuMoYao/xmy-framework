package com.xmy.framework.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * {@link ValuePool} 注解对应的 Jakarta Bean Validation 校验器。
 */
public class ValuePoolValidator implements ConstraintValidator<ValuePool, Object> {

    private Set<String> allowedValues;

    private String customMessage;

    private String defaultMessageTemplate;

    @Override
    public void initialize(ValuePool constraintAnnotation) {
        this.customMessage = constraintAnnotation.message();
        this.allowedValues = parseAllowedValues(constraintAnnotation.value());
        this.defaultMessageTemplate = buildDefaultMessageTemplate(this.allowedValues);
    }

    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }

        boolean valid;
        if (value instanceof Collection<?> collection) {
            valid = true;
            for (Object element : collection) {
                if (element != null && !isAllowed(element)) {
                    valid = false;
                    break;
                }
            }
        } else {
            valid = isAllowed(value);
        }

        if (valid) {
            return true;
        }

        if (!StringUtils.hasText(customMessage) && context != null) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(defaultMessageTemplate)
                    .addConstraintViolation();
        }
        return false;
    }

    private boolean isAllowed(Object candidate) {
        String text = candidate instanceof Enum<?> enumValue
                ? enumValue.name()
                : String.valueOf(candidate);
        return allowedValues.contains(text);
    }

    private static Set<String> parseAllowedValues(String raw) {
        if (!StringUtils.hasText(raw)) {
            throw new IllegalArgumentException("@ValuePool 的可选值不能为空");
        }

        Set<String> values = new LinkedHashSet<>();
        for (String part : raw.split(",", -1)) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                values.add(trimmed);
            }
        }
        if (values.isEmpty()) {
            throw new IllegalArgumentException("@ValuePool 的可选值不能为空");
        }
        return Collections.unmodifiableSet(values);
    }

    private static String buildDefaultMessageTemplate(Set<String> allowedValues) {
        String display = allowedValues.stream()
                .collect(Collectors.joining(", ", "[", "]"));
        return escapeMessageTemplate("参数值不在可选范围内，可选值: " + display);
    }

    private static String escapeMessageTemplate(String message) {
        return message
                .replace("\\", "\\\\")
                .replace("{", "\\{")
                .replace("}", "\\}")
                .replace("$", "\\$");
    }
}
