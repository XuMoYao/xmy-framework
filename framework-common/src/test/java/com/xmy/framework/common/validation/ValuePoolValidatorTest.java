package com.xmy.framework.common.validation;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.ValidationException;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValuePoolValidatorTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    enum Gender {
        MALE, FEMALE, OTHER
    }

    static class BasicReq {
        @ValuePool("MALE,FEMALE")
        String gender;

        @ValuePool(value = "0, 1, 2", message = "状态不合法")
        Integer status;

        @ValuePool("100,200")
        Long longCode;

        @ValuePool("MALE,FEMALE")
        Gender enumGender;
    }

    static class CollectionReq {
        @ValuePool("A,B")
        List<String> tags;

        List<@ValuePool(value = "alipay,wechat", message = "渠道无效") String> channels;
    }

    static class SpecialCharReq {
        @ValuePool("{a},$100")
        String val;
    }

    static class EmptyPoolReq {
        @ValuePool(" , ")
        String val;
    }

    @Test
    void shouldAllowNullAndValidValuesAcrossTypes() {
        BasicReq req = new BasicReq();
        req.gender = null;
        req.status = 1;
        req.longCode = 200L;
        req.enumGender = Gender.MALE;

        assertThat(validator.validate(req)).isEmpty();
    }

    @Test
    void shouldRejectInvalidValuesWithDefaultAndCustomMessages() {
        BasicReq req = new BasicReq();
        req.gender = "UNKNOWN";
        req.status = 9;
        req.longCode = 300L;
        req.enumGender = Gender.OTHER;

        Set<ConstraintViolation<BasicReq>> violations = validator.validate(req);
        assertThat(violations).hasSize(4);
        assertThat(violations)
                .extracting(v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage)
                .containsExactlyInAnyOrder(
                        Tuple.tuple("gender", "参数值不在可选范围内，可选值: [MALE, FEMALE]"),
                        Tuple.tuple("status", "状态不合法"),
                        Tuple.tuple("longCode", "参数值不在可选范围内，可选值: [100, 200]"),
                        Tuple.tuple("enumGender", "参数值不在可选范围内，可选值: [MALE, FEMALE]")
                );
    }

    @Test
    void shouldValidateCollectionAndTypeUseElements() {
        CollectionReq valid = new CollectionReq();
        valid.tags = List.of("A", "B");
        valid.channels = List.of("alipay", "wechat");
        assertThat(validator.validate(valid)).isEmpty();

        CollectionReq invalid = new CollectionReq();
        invalid.tags = List.of("A", "C");
        invalid.channels = List.of("alipay", "bad");

        Set<ConstraintViolation<CollectionReq>> violations = validator.validate(invalid);
        assertThat(violations).hasSize(2);
        assertThat(violations)
                .extracting(ConstraintViolation::getMessage)
                .containsExactlyInAnyOrder("参数值不在可选范围内，可选值: [A, B]", "渠道无效");
    }

    @Test
    void shouldEscapeSpecialCharactersInDefaultMessageTemplate() {
        SpecialCharReq req = new SpecialCharReq();
        req.val = "other";

        Set<ConstraintViolation<SpecialCharReq>> violations = validator.validate(req);
        assertThat(violations).hasSize(1);
        assertThat(violations.iterator().next().getMessage())
                .isEqualTo("参数值不在可选范围内，可选值: [{a}, $100]");
    }

    @Test
    void shouldFailFastWhenPoolDefinitionIsEmpty() {
        EmptyPoolReq req = new EmptyPoolReq();
        req.val = "x";

        assertThatThrownBy(() -> validator.validate(req))
                .isInstanceOf(ValidationException.class);
    }
}
