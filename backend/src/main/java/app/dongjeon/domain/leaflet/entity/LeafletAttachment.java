package app.dongjeon.domain.leaflet.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

import static lombok.AccessLevel.PROTECTED;

// 전단 이미지. 수정 일시 없이 지우고 다시 올린다.
@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
@EntityListeners(AuditingEntityListener.class)
@Table(name = "leaflet_attachments")
public class LeafletAttachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "leaflet_id")
    private Leaflet leaflet;

    @Column(name = "file_type")
    @Enumerated(EnumType.STRING)
    private LeafletFileType fileType;

    // 업로드한 원래 파일명
    @Column(name = "file_name")
    private String fileName;

    // 서버 저장 경로. S3 로 옮기면 S3 키로 그대로 쓴다.
    @Column(name = "file_path")
    private String filePath;

    @Column(name = "file_ext")
    private String fileExt;

    @Column(name = "mime_type")
    private String mimeType;

    // 바이트
    @Column(name = "file_size")
    private Integer fileSize;

    @Column
    private Integer width;

    @Column
    private Integer height;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @CreatedBy
    @Column(name = "created_by", updatable = false)
    private Integer createdBy;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Builder
    public LeafletAttachment(Leaflet leaflet, LeafletFileType fileType, String fileName, String filePath,
                             String fileExt, String mimeType, Integer fileSize, Integer width, Integer height,
                             Integer sortOrder) {
        this.leaflet = leaflet;
        this.fileType = fileType;
        this.fileName = fileName;
        this.filePath = filePath;
        this.fileExt = fileExt;
        this.mimeType = mimeType;
        this.fileSize = fileSize;
        this.width = width;
        this.height = height;
        this.sortOrder = sortOrder != null ? sortOrder : 0;
    }

    public void changeSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public void delete() {
        this.deletedAt = LocalDateTime.now();
    }
}
