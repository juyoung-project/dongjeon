package app.dongjeon.domain.leaflet.dto;

import app.dongjeon.domain.leaflet.entity.LeafletAttachment;

public record LeafletImageResponse(Integer id, String url, Integer sortOrder) {

    public static LeafletImageResponse from(LeafletAttachment attachment) {
        return new LeafletImageResponse(attachment.getId(), urlOf(attachment.getFilePath()), attachment.getSortOrder());
    }

    public static String urlOf(String filePath) {
        return "/files/" + filePath;
    }
}
