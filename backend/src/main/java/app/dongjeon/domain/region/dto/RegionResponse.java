package app.dongjeon.domain.region.dto;

import app.dongjeon.domain.region.entity.Region;

public record RegionResponse(String code, String sido, String sigungu, String dong) {

    public static RegionResponse from(Region region) {
        return new RegionResponse(region.getCode(), region.getSido(), region.getSigungu(), region.getDong());
    }
}
