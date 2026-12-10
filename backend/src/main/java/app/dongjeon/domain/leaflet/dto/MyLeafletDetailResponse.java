package app.dongjeon.domain.leaflet.dto;

import app.dongjeon.domain.leaflet.entity.LeafletPhase;
import app.dongjeon.domain.leaflet.entity.LeafletRejectReason;

import java.time.LocalDate;
import java.util.List;

public record MyLeafletDetailResponse(Integer id, Integer categoryId, String title, String summary,
                                      String description, String linkUrl, LocalDate startDate, LocalDate endDate,
                                      List<String> regionCodes, List<LeafletImageResponse> images,
                                      LeafletPhase phase, LeafletRejectReason rejectReason, String rejectMemo) {
}
