package app.dongjeon.domain.leaflet.dto;

// 사진 한 칸. 기존 사진(attachmentId)이거나 새로 올린 파일(newFileIndex) 중 정확히 하나만 값이 있다.
public record LeafletImageSlot(Integer attachmentId, Integer newFileIndex) {
}
