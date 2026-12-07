package com.xmy.framework.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 值池校验注解：校验字段或参数值是否属于指定的合法取值集合。
 *
 * <p>合法值通过 {@link #value()} 以英文逗号分隔传入，支持以下两种写法（可混用）：
 * <ul>
 *     <li>纯枚举值：{@code @ValuePool("1,2,3")} 或 {@code @ValuePool("S,L")}</li>
 *     <li>中文注释 + 英文冒号 + 枚举值：{@code @ValuePool("阳历:S,阴历:L")} 或 {@code @ValuePool("待支付:0,已支付:1")}</li>
 * </ul>
 *
 * <p>支持 {@code null} 值（非空校验请配合 {@code @NotNull} / {@code @NotBlank} 使用）。
 */
@Documented
@Constraint(validatedBy = ValuePoolValidator.class)
@Target({
        ElementType.METHOD,
        ElementType.FIELD,
        ElementType.ANNOTATION_TYPE,
        ElementType.CONSTRUCTOR,
        ElementType.PARAMETER,
        ElementType.TYPE_USE
})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValuePool {

    /**
     * 可选枚举值，多个值使用英文逗号分隔，支持 {@code "枚举值"} 或 {@code "中文注释:枚举值"} 格式。
     */
    String value();

    /**
     * 可选的自定义报错信息；未指定或为空白时使用包含可选值列表的默认报错信息。
     */
    String message() default "";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
