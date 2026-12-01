package com.xmy.framework.common.code;

import com.xmy.framework.common.config.ServiceProperties;
import lombok.RequiredArgsConstructor;

import java.util.Locale;

/**
 * 错误码解析器：把 {@link ErrorCode} 的数字编码拼接为「服务名缩写.数字编码」的完整错误码。
 */
@RequiredArgsConstructor
public class ErrorCodeResolver {

    private static final String SEPARATOR = ".";

    private final ServiceProperties properties;

    public String resolve(ErrorCode errorCode) {
        String prefix = properties.getAbbr().trim().toUpperCase(Locale.ROOT);
        return prefix + SEPARATOR + errorCode.getCode();
    }
}
