package app.dongjeon.domain.admin.service;

import app.dongjeon.domain.admin.entity.AdminAction;
import app.dongjeon.domain.admin.entity.AdminAuditLog;
import app.dongjeon.domain.admin.entity.AdminTargetType;
import app.dongjeon.domain.admin.repository.AdminAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class AdminAuditLogWriter {

    private final AdminAuditLogRepository adminAuditLogRepository;
    private final JsonMapper jsonMapper;

    // 처리와 같은 트랜잭션에 묶여야 기록 없이 반영되는 일이 없다.
    @Transactional(propagation = Propagation.MANDATORY)
    public void writeLog(Integer adminId, AdminAction action, AdminTargetType targetType, Integer targetId,
                         Map<String, Object> before, Map<String, Object> after, String ip) {
        adminAuditLogRepository.save(AdminAuditLog.builder()
                .adminId(adminId)
                .action(action)
                .targetType(targetType)
                .targetId(targetId)
                .beforeData(before == null ? null : jsonMapper.writeValueAsString(before))
                .afterData(after == null ? null : jsonMapper.writeValueAsString(after))
                .ip(ip)
                .build());
    }

    public String readReason(AdminAuditLog log) {
        if (log.getAfterData() == null) {
            return null;
        }
        JsonNode reason = jsonMapper.readTree(log.getAfterData()).get("reason");
        return reason == null || reason.isNull() ? null : reason.asString();
    }
}
