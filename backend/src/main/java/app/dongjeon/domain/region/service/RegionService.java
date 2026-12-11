package app.dongjeon.domain.region.service;

import app.dongjeon.domain.region.dto.RegionResponse;
import app.dongjeon.domain.region.repository.RegionRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@AllArgsConstructor
public class RegionService {

    private final RegionRepository regionRepository;

    @Transactional(readOnly = true)
    public List<RegionResponse> getServiceRegions() {
        return regionRepository.findAllByActiveTrueAndDeletedAtIsNullOrderBySidoAscSigunguAscDongAsc()
                .stream()
                .map(RegionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RegionResponse> getOpenRegionList() {
        return regionRepository.findAllByOpenTrueAndActiveTrueAndDeletedAtIsNullOrderBySidoAscSigunguAscDongAsc()
                .stream()
                .map(RegionResponse::from)
                .toList();
    }
}
