package app.dongjeon.domain.admin.service;

import app.dongjeon.domain.admin.entity.AdminAction;
import app.dongjeon.domain.admin.entity.AdminAuditLog;
import app.dongjeon.domain.admin.entity.AdminTargetType;
import app.dongjeon.domain.admin.repository.AdminAuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AdminAuditLogWriterTest {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private AdminAuditLogRepository repository;
    private AdminAuditLogWriter writer;

    @BeforeEach
    void setUp() {
        repository = mock(AdminAuditLogRepository.class);
        writer = new AdminAuditLogWriter(repository, jsonMapper);
    }

    private AdminAuditLog captureSaved() {
        ArgumentCaptor<AdminAuditLog> captor = ArgumentCaptor.forClass(AdminAuditLog.class);
        verify(repository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void writeLog_serializesBeforeAndAfter() {
        writer.writeLog(1, AdminAction.LEAFLET_APPROVE, AdminTargetType.LEAFLET, 5,
                Map.of("status", "PENDING"), Map.of("status", "APPROVED", "reviewId", 7), "127.0.0.1");

        AdminAuditLog saved = captureSaved();
        assertThat(saved.getAdminId()).isEqualTo(1);
        assertThat(saved.getAction()).isEqualTo(AdminAction.LEAFLET_APPROVE);
        assertThat(saved.getTargetType()).isEqualTo(AdminTargetType.LEAFLET);
        assertThat(saved.getTargetId()).isEqualTo(5);
        assertThat(saved.getIp()).isEqualTo("127.0.0.1");
        assertThat(jsonMapper.readValue(saved.getBeforeData(), Map.class))
                .isEqualTo(Map.of("status", "PENDING"));
        assertThat(jsonMapper.readValue(saved.getAfterData(), Map.class))
                .isEqualTo(Map.of("status", "APPROVED", "reviewId", 7));
    }

    @Test
    void writeLog_nullBefore_storesNull() {
        writer.writeLog(1, AdminAction.STORE_SUSPEND, AdminTargetType.STORE, 3,
                null, Map.of("status", "INACTIVE"), "127.0.0.1");

        assertThat(captureSaved().getBeforeData()).isNull();
    }

    @Test
    void readReason_returnsReason() {
        AdminAuditLog log = AdminAuditLog.builder()
                .afterData("{\"status\":\"INACTIVE\",\"reason\":\"허위 전단\"}")
                .build();

        assertThat(writer.readReason(log)).isEqualTo("허위 전단");
    }

    @Test
    void readReason_noReason_returnsNull() {
        AdminAuditLog log = AdminAuditLog.builder().afterData("{\"status\":\"ACTIVE\"}").build();
        AdminAuditLog noData = AdminAuditLog.builder().build();

        assertThat(writer.readReason(log)).isNull();
        assertThat(writer.readReason(noData)).isNull();
    }
}
