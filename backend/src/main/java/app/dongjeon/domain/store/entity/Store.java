package app.dongjeon.domain.store.entity;

import app.dongjeon.common.entity.BaseEntity;
import app.dongjeon.common.geo.Coordinate;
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
                 BigDecimal latitude, BigDecimal longitude) {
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
        this.latitude = latitude;
        this.longitude = longitude;
        this.status = StoreStatus.ACTIVE;
    }

    // coordinate 가 null 이면 기존 좌표를 유지한다(도로명 주소가 그대로일 때).
    public void update(String name, String phone, String businessHours, String zipCode, String roadAddress,
                       String jibunAddress, String addressDetail, Coordinate coordinate) {
        this.name = name;
        this.phone = phone;
        this.businessHours = businessHours;
        this.zipCode = zipCode;
        this.roadAddress = roadAddress;
        this.jibunAddress = jibunAddress;
        this.addressDetail = addressDetail;
        if (coordinate != null) {
            this.latitude = coordinate.latitude();
            this.longitude = coordinate.longitude();
        }
    }
}
