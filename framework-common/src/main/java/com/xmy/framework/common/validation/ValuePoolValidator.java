package com.xmy.framework.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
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
        Map<String, String> valueToLabel = parseValuePool(constraintAnnotation.value());
        this.allowedValues = Collections.unmodifiableSet(valueToLabel.keySet());
        this.defaultMessageTemplate = buildDefaultMessageTemplate(valueToLabel);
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

    private static Map<String, String> parseValuePool(String raw) {
        if (!StringUtils.hasText(raw)) {
            throw new IllegalArgumentException("@ValuePool 的可选值不能为空");
        }

        Map<String, String> valueToLabel = new LinkedHashMap<>();
        for (String part : raw.split(",", -1)) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }

            int colonIndex = trimmed.indexOf(':');
            if (colonIndex >= 0) {
                String label = trimmed.substring(0, colonIndex).trim();
                String val = trimmed.substring(colonIndex + 1).trim();
                if (val.isEmpty()) {
                    throw new IllegalArgumentException("@ValuePool 格式错误，冒号后缺少枚举值: " + trimmed);
                }
                valueToLabel.put(val, label);
            } else {
                valueToLabel.put(trimmed, "");
            }
        }

        if (valueToLabel.isEmpty()) {
            throw new IllegalArgumentException("@ValuePool 的可选值不能为空");
        }
        return valueToLabel;
    }

    private static String buildDefaultMessageTemplate(Map<String, String> valueToLabel) {
        String display = valueToLabel.entrySet().stream()
                .map(entry -> StringUtils.hasText(entry.getValue())
                        ? entry.getKey() + "(" + entry.getValue() + ")"
                        : entry.getKey())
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
