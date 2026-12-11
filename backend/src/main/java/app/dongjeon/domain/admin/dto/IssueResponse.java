package app.dongjeon.domain.admin.dto;

import app.dongjeon.domain.leaflet.entity.LeafletIssue;
import app.dongjeon.domain.leaflet.entity.LeafletIssueReason;

import java.time.LocalDateTime;

public record IssueResponse(
        Integer id,
        LeafletIssueReason reason,
        String detail,
        LocalDateTime createdAt,
        // 로그인한 회원이 알린 신고
        boolean loggedIn
) {
    public static IssueResponse from(LeafletIssue issue) {
        return new IssueResponse(issue.getId(), issue.getReasonCode(), issue.getDetail(), issue.getCreatedAt(),
                issue.getUserId() != null);
    }
}
