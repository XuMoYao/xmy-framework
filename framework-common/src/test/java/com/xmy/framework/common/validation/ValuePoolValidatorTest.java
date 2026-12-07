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

        @ValuePool(value = "待支付:0, 已支付:1, 已取消:2", message = "状态不合法")
        Integer status;

        @ValuePool("阳历:S,阴历:L")
        String birthdayType;

        @ValuePool("100,200")
        Long longCode;

        @ValuePool("男:MALE,女:FEMALE")
        Gender enumGender;
    }

    static class CollectionReq {
        @ValuePool("A,B")
        List<String> tags;

        List<@ValuePool(value = "支付宝:alipay,微信:wechat", message = "渠道无效") String> channels;
    }

    static class SpecialCharReq {
        @ValuePool("模板:{a},金额:$100")
        String val;
    }

    static class EmptyPoolReq {
        @ValuePool(" , ")
        String val;
    }

    static class MissingValueAfterColonReq {
        @ValuePool("阳历:")
        String val;
    }

    @Test
    void shouldAllowNullAndValidValuesAcrossFormats() {
        BasicReq req = new BasicReq();
        req.gender = null;
        req.status = 1;
        req.birthdayType = "S";
        req.longCode = 200L;
        req.enumGender = Gender.MALE;

        assertThat(validator.validate(req)).isEmpty();
    }

    @Test
    void shouldRejectInvalidValuesWithDefaultAndCustomMessages() {
        BasicReq req = new BasicReq();
        req.gender = "UNKNOWN";
        req.status = 9;
        req.birthdayType = "阳历"; // 仅允许冒号后的枚举值 S / L，不允许中文注释本身
        req.longCode = 300L;
        req.enumGender = Gender.OTHER;

        Set<ConstraintViolation<BasicReq>> violations = validator.validate(req);
        assertThat(violations).hasSize(5);
        assertThat(violations)
                .extracting(v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage)
                .containsExactlyInAnyOrder(
                        Tuple.tuple("gender", "参数值不在可选范围内，可选值: [MALE, FEMALE]"),
                        Tuple.tuple("status", "状态不合法"),
                        Tuple.tuple("birthdayType", "参数值不在可选范围内，可选值: [S(阳历), L(阴历)]"),
                        Tuple.tuple("longCode", "参数值不在可选范围内，可选值: [100, 200]"),
                        Tuple.tuple("enumGender", "参数值不在可选范围内，可选值: [MALE(男), FEMALE(女)]")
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
                .isEqualTo("参数值不在可选范围内，可选值: [{a}(模板), $100(金额)]");
    }

    @Test
    void shouldFailFastWhenPoolDefinitionIsInvalid() {
        EmptyPoolReq emptyReq = new EmptyPoolReq();
        emptyReq.val = "x";
        assertThatThrownBy(() -> validator.validate(emptyReq))
                .isInstanceOf(ValidationException.class);

        MissingValueAfterColonReq missingValReq = new MissingValueAfterColonReq();
        missingValReq.val = "x";
        assertThatThrownBy(() -> validator.validate(missingValReq))
                .isInstanceOf(ValidationException.class);
    }
}
