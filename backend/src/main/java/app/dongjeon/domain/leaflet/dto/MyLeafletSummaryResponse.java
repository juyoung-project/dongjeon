package app.dongjeon.domain.leaflet.dto;

import app.dongjeon.domain.leaflet.entity.LeafletIssueReason;
import app.dongjeon.domain.leaflet.entity.LeafletPhase;
import app.dongjeon.domain.leaflet.entity.LeafletRejectReason;

import java.time.LocalDateTime;
import java.util.List;

public record MyLeafletSummaryResponse(Integer id, String categoryCode, String title, String summary,
                                       LeafletPhase phase, LocalDateTime startAt, LocalDateTime endAt,
                                       int viewCount, int saveCount, String coverImageUrl,
                                       LocalDateTime requestedAt, LeafletRejectReason rejectReason,
                                       String rejectMemo,
                                       // 신고로 내려진 전단의 처리된 신고 사유(중복 없음). 그 밖에는 빈 목록
                                       List<LeafletIssueReason> hiddenReasons) {
}
