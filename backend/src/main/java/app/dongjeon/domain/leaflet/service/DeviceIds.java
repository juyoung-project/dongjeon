package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;

import java.util.UUID;
import java.util.regex.Pattern;

// 저장·신고·가게 추천이 X-Device-Id 헤더로 받는 기기 ID 를 같은 규칙으로 검사한다.
public final class DeviceIds {

    // UUID.fromString 은 "1-1-1-1-1" 같은 축약형도 받아서 형식을 직접 검사한다.
    private static final Pattern UUID_FORMAT =
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private DeviceIds() {
    }

    public static String normalize(String deviceId) {
        if (deviceId == null || !UUID_FORMAT.matcher(deviceId).matches()) {
            throw new ApiException(ErrorType.INVALID_REQUEST);
        }
        return UUID.fromString(deviceId).toString();
    }
}
