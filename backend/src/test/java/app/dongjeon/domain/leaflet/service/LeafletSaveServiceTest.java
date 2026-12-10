package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.category.entity.Category;
import app.dongjeon.domain.leaflet.dto.SavedLeafletResponse;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletAttachment;
import app.dongjeon.domain.leaflet.entity.LeafletPhase;
import app.dongjeon.domain.leaflet.entity.LeafletSave;
import app.dongjeon.domain.leaflet.entity.LeafletStatus;
import app.dongjeon.domain.leaflet.repository.LeafletAttachmentRepository;
import app.dongjeon.domain.leaflet.repository.LeafletSaveRepository;
import app.dongjeon.domain.store.entity.Store;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LeafletSaveServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 12, 0);
    private static final String DEVICE_ID = UUID.randomUUID().toString();

    private LeafletSaveWriter writer;
    private LeafletSaveRepository saveRepository;
    private LeafletAttachmentRepository attachmentRepository;
    private LeafletSaveService service;

    @BeforeEach
    void setUp() {
        writer = mock(LeafletSaveWriter.class);
        saveRepository = mock(LeafletSaveRepository.class);
        attachmentRepository = mock(LeafletAttachmentRepository.class);
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new LeafletSaveService(writer, saveRepository, attachmentRepository, clock);
    }

    private void assertInvalid(Runnable call) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.INVALID_REQUEST));
        verifyNoInteractions(writer);
    }

    @Test
    void saveLeaflet_delegates() {
        service.saveLeaflet(3, 5, DEVICE_ID);

        verify(writer).saveLeaflet(3, 5, DEVICE_ID);
    }

    @Test
    void saveLeaflet_badDeviceId_badRequest() {
        assertInvalid(() -> service.saveLeaflet(3, 5, "not-a-uuid"));
        assertInvalid(() -> service.saveLeaflet(3, 5, "1-1-1-1-1"));
        assertInvalid(() -> service.saveLeaflet(3, 5, ""));
        assertInvalid(() -> service.saveLeaflet(3, 5, null));
    }

    @Test
    void unsaveLeaflet_badDeviceId_badRequest() {
        assertInvalid(() -> service.unsaveLeaflet(3, 5, "not-a-uuid"));
        assertInvalid(() -> service.unsaveLeaflet(3, 5, null));
    }

    @Test
    void saveLeaflet_uniqueViolation_treatedAsAlreadySaved() {
        doThrow(new DataIntegrityViolationException("Duplicate entry for key 'leaflet_saves.uq_leaflet_saves_user_leaflet'"))
                .when(writer).saveLeaflet(3, 5, DEVICE_ID);

        assertThatCode(() -> service.saveLeaflet(3, 5, DEVICE_ID)).doesNotThrowAnyException();
    }

    @Test
    void saveLeaflet_otherIntegrityViolation_rethrown() {
        doThrow(new DataIntegrityViolationException("Column 'device_id' cannot be null"))
                .when(writer).saveLeaflet(3, 5, DEVICE_ID);

        assertThatThrownBy(() -> service.saveLeaflet(3, 5, DEVICE_ID))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void unsaveLeaflet_delegates() {
        service.unsaveLeaflet(3, 5, DEVICE_ID);

        verify(writer).unsaveLeaflet(3, 5, DEVICE_ID);
    }

    private LeafletSave savedLeaflet(int id, LeafletStatus status, LocalDateTime startAt, LocalDateTime endAt,
                                     boolean storeSuspended) {
        return savedLeaflet(id, status, startAt, endAt, storeSuspended, false);
    }

    private LeafletSave savedLeaflet(int id, LeafletStatus status, LocalDateTime startAt, LocalDateTime endAt,
                                     boolean storeSuspended, boolean storeDeleted) {
        Store store = Store.builder().name("가게" + id).build();
        if (storeSuspended) {
            store.suspend();
        }
        if (storeDeleted) {
            ReflectionTestUtils.setField(store, "deletedAt", NOW.minusDays(1));
        }
        Leaflet leaflet = Leaflet.builder().store(store).category(new Category("CAFE", "카페", null, 1))
                .title("전단" + id).summary("요약").startAt(startAt).endAt(endAt).build();
        leaflet.changeStatus(status);
        ReflectionTestUtils.setField(leaflet, "id", id);
        return LeafletSave.builder().leaflet(leaflet).build();
    }

    @Test
    void getSavedLeafletList_marksVisibleAndPhase() {
        LeafletSave live = savedLeaflet(1, LeafletStatus.APPROVED, NOW.minusDays(1), NOW.plusDays(1), false);
        LeafletSave expired = savedLeaflet(2, LeafletStatus.APPROVED, NOW.minusDays(5), NOW.minusDays(1), false);
        LeafletSave suspended = savedLeaflet(3, LeafletStatus.APPROVED, NOW.minusDays(1), NOW.plusDays(1), true);
        LeafletSave storeDeleted = savedLeaflet(4, LeafletStatus.APPROVED, NOW.minusDays(1), NOW.plusDays(1), false, true);
        when(saveRepository.findAllByUser_IdAndLeaflet_DeletedAtIsNullOrderByIdDesc(3))
                .thenReturn(List.of(live, expired, suspended, storeDeleted));
        LeafletAttachment cover = mock(LeafletAttachment.class);
        when(cover.getLeaflet()).thenReturn(live.getLeaflet());
        when(cover.getFilePath()).thenReturn("a/b.jpg");
        when(attachmentRepository.findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(anyCollection()))
                .thenReturn(List.of(cover));

        List<SavedLeafletResponse> result = service.getSavedLeafletList(3);

        assertThat(result).extracting(r -> r.leaflet().id()).containsExactly(1, 2, 3, 4);
        assertThat(result).extracting(SavedLeafletResponse::visible).containsExactly(true, false, false, false);
        assertThat(result).extracting(SavedLeafletResponse::phase)
                .containsExactly(LeafletPhase.LIVE, LeafletPhase.EXPIRED, LeafletPhase.LIVE, LeafletPhase.LIVE);
        assertThat(result).allSatisfy(r -> {
            assertThat(r.leaflet().saved()).isTrue();
            assertThat(r.leaflet().distanceM()).isNull();
        });
        assertThat(result.get(0).leaflet().coverImageUrl()).isEqualTo("/files/a/b.jpg");
        assertThat(result.get(1).leaflet().coverImageUrl()).isNull();
    }

    @Test
    void getSavedLeafletList_empty_noAttachmentQuery() {
        when(saveRepository.findAllByUser_IdAndLeaflet_DeletedAtIsNullOrderByIdDesc(3)).thenReturn(List.of());

        assertThat(service.getSavedLeafletList(3)).isEmpty();
        verifyNoInteractions(attachmentRepository);
    }
}
