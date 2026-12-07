package com.xmy.framework.common.validation;

import com.xmy.TestApplication;
import com.xmy.framework.common.model.Response;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = {
                TestApplication.class,
                ValuePoolGlobalExceptionHandlerTest.DemoController.class,
                ValuePoolGlobalExceptionHandlerTest.DemoService.class
        },
        properties = "xmy.service.abbr=test"
)
@AutoConfigureMockMvc
class ValuePoolGlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Data
    static class CreateOrderReq {
        @NotBlank(message = "订单号不能为空")
        private String orderNo;

        @ValuePool(value = "已创建:1,已支付:2", message = "订单状态不合法")
        private Integer status;
    }

    @Data
    static class DefaultMsgReq {
        @ValuePool("阳历:S,阴历:L")
        private String birthdayType;
    }

    @Validated
    @Service
    static class DemoService {
        public void check(@ValuePool(value = "1,2", message = "服务层状态非法") Integer status) {
        }
    }

    @RestController
    @RequestMapping("/test/value-pool")
    @RequiredArgsConstructor
    static class DemoController {

        private final DemoService demoService;

        @PostMapping("/body")
        public Response<Void> body(@RequestBody @Valid CreateOrderReq req) {
            return Response.success();
        }

        @PostMapping("/body-default")
        public Response<Void> bodyDefault(@RequestBody @Valid DefaultMsgReq req) {
            return Response.success();
        }

        @GetMapping("/param")
        public Response<Void> param(@RequestParam @ValuePool("阳历:S,阴历:L") String birthdayType) {
            return Response.success();
        }

        @GetMapping("/service")
        public Response<Void> service(@RequestParam Integer status) {
            demoService.check(status);
            return Response.success();
        }
    }

    @Test
    void shouldHandleRequestBodyValidationFailure() throws Exception {
        mockMvc.perform(post("/test/value-pool/body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\":\"NO1\",\"status\":9}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("TEST.0422"))
                .andExpect(jsonPath("$.message").value("status: 订单状态不合法"));
    }

    @Test
    void shouldHandleRequestBodyDefaultMessageFailure() throws Exception {
        mockMvc.perform(post("/test/value-pool/body-default")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"birthdayType\":\"X\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("TEST.0422"))
                .andExpect(jsonPath("$.message").value("birthdayType: 参数值不在可选范围内，可选值: [S(阳历), L(阴历)]"));
    }

    @Test
    void shouldHandleControllerMethodParamValidationFailure() throws Exception {
        mockMvc.perform(get("/test/value-pool/param").param("birthdayType", "X"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("TEST.0422"))
                .andExpect(jsonPath("$.message").value("参数值不在可选范围内，可选值: [S(阳历), L(阴历)]"));
    }

    @Test
    void shouldHandleServiceConstraintViolationFailure() throws Exception {
        mockMvc.perform(get("/test/value-pool/service").param("status", "9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("TEST.0422"))
                .andExpect(jsonPath("$.message").value("check.status: 服务层状态非法"));
    }

    @Test
    void shouldPassWhenValueInPool() throws Exception {
        mockMvc.perform(post("/test/value-pool/body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\":\"NO1\",\"status\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));

        mockMvc.perform(get("/test/value-pool/param").param("birthdayType", "L"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));
    }
}
