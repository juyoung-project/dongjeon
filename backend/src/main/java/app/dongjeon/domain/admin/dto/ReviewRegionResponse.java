package app.dongjeon.domain.admin.dto;

import app.dongjeon.domain.region.entity.Region;

public record ReviewRegionResponse(String code, String name) {

    public static ReviewRegionResponse from(Region region) {
        String name = region.getSigungu() == null ? region.getDong() : region.getSigungu() + " " + region.getDong();
        return new ReviewRegionResponse(region.getCode(), name);
    }
}
