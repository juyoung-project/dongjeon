package app.dongjeon.domain.admin.dto;

import app.dongjeon.domain.region.entity.Region;

public record RegionSearchItemResponse(String code, String sido, String sigungu, String dong, boolean open) {

    public static RegionSearchItemResponse from(Region region) {
        return new RegionSearchItemResponse(region.getCode(), region.getSido(), region.getSigungu(), region.getDong(),
                region.isOpen());
    }
}
