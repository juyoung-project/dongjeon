package app.dongjeon.domain.admin.repository;

import app.dongjeon.domain.admin.entity.AdminAction;
import app.dongjeon.domain.admin.entity.AdminAuditLog;
import app.dongjeon.domain.admin.entity.AdminTargetType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog, Integer> {

    Optional<AdminAuditLog> findFirstByTargetTypeAndTargetIdAndActionOrderByIdDesc(
            AdminTargetType targetType, Integer targetId, AdminAction action);
}
