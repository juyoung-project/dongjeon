package app.dongjeon.domain.store.entity;

import app.dongjeon.common.entity.BaseEntity;
import app.dongjeon.common.geo.GeocodedAddress;
import app.dongjeon.domain.user.entity.User;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.LastModifiedBy;

import java.math.BigDecimal;

import static lombok.AccessLevel.PROTECTED;

@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
@Table(name = "stores")
public class Store extends BaseEntity {

    // 가게 주인(사장님)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column
    private String name;

    // 사업자등록번호, 숫자만 10자리
    @Column(name = "business_no")
    private String businessNo;

    @Column(name = "ceo_name")
    private String ceoName;

    // 숫자만
    @Column
    private String phone;

    // 자유 입력. 기획에 "지금 영업 중" 같은 시간 계산 기능이 없어 구조화하지 않는다.
    @Column(name = "business_hours")
    private String businessHours;

    @Column(name = "zip_code")
    private String zipCode;

    @Column(name = "road_address")
    private String roadAddress;

    @Column(name = "jibun_address")
    private String jibunAddress;

    @Column(name = "address_detail")
    private String addressDetail;

    // 가게가 있는 법정동. 주소 변환 결과에 없으면 비어 있다.
    @Column(name = "region_code")
    private String regionCode;

    @Column
    private BigDecimal latitude;

    @Column
    private BigDecimal longitude;

    @Column
    @Enumerated(EnumType.STRING)
    private StoreStatus status;

    @CreatedBy
    @Column(name = "created_by", updatable = false)
    private Integer createdBy;

    @LastModifiedBy
    @Column(name = "updated_by")
    private Integer updatedBy;

    @Builder
    public Store(User user, String name, String businessNo, String ceoName, String phone, String businessHours,
                 String zipCode, String roadAddress, String jibunAddress, String addressDetail,
                 String regionCode, BigDecimal latitude, BigDecimal longitude) {
        this.user = user;
        this.name = name;
        this.businessNo = businessNo;
        this.ceoName = ceoName;
        this.phone = phone;
        this.businessHours = businessHours;
        this.zipCode = zipCode;
        this.roadAddress = roadAddress;
        this.jibunAddress = jibunAddress;
        this.addressDetail = addressDetail;
        this.regionCode = regionCode;
        this.latitude = latitude;
        this.longitude = longitude;
        this.status = StoreStatus.ACTIVE;
    }

    // location 이 null 이면 기존 좌표와 동을 유지한다(도로명 주소가 그대로일 때).
    public void update(String name, String phone, String businessHours, String zipCode, String roadAddress,
                       String jibunAddress, String addressDetail, GeocodedAddress location) {
        this.name = name;
        this.phone = phone;
        this.businessHours = businessHours;
        this.zipCode = zipCode;
        this.roadAddress = roadAddress;
        this.jibunAddress = jibunAddress;
        this.addressDetail = addressDetail;
        if (location != null) {
            this.latitude = location.coordinate().latitude();
            this.longitude = location.coordinate().longitude();
            this.regionCode = location.regionCode();
        }
    }

    public void suspend() {
        this.status = StoreStatus.INACTIVE;
    }

    public void resume() {
        this.status = StoreStatus.ACTIVE;
    }
}
