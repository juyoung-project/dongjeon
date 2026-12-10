package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletEventType;
import app.dongjeon.domain.leaflet.entity.LeafletSave;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.leaflet.repository.LeafletSaveRepository;
import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.user.entity.User;
import app.dongjeon.domain.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LeafletSaveWriterTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 12, 0);
    private static final int USER_ID = 3;
    private static final int LEAFLET_ID = 5;
    private static final String DEVICE_ID = UUID.randomUUID().toString();

    private LeafletSaveRepository saveRepository;
    private LeafletRepository leafletRepository;
    private UserRepository userRepository;
    private LeafletEventWriter eventWriter;
    private LeafletSaveWriter writer;
    private Leaflet leaflet;
    private User user;

    @BeforeEach
    void setUp() {
        saveRepository = mock(LeafletSaveRepository.class);
        leafletRepository = mock(LeafletRepository.class);
        userRepository = mock(UserRepository.class);
        eventWriter = mock(LeafletEventWriter.class);
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        writer = new LeafletSaveWriter(saveRepository, leafletRepository, userRepository, eventWriter, clock);

        Store store = Store.builder().name("가게").build();
        ReflectionTestUtils.setField(store, "id", 7);
        leaflet = Leaflet.builder().store(store).title("전단").build();
        ReflectionTestUtils.setField(leaflet, "id", LEAFLET_ID);
        user = User.builder().name("홍길동").build();
        when(userRepository.getReferenceById(USER_ID)).thenReturn(user);
    }

    @Test
    void saveLeaflet_new_savesIncrementsAndLogs() {
        when(leafletRepository.findVisibleById(LEAFLET_ID, NOW)).thenReturn(Optional.of(leaflet));
        when(saveRepository.findByUser_IdAndLeaflet_Id(USER_ID, LEAFLET_ID)).thenReturn(Optional.empty());

        writer.saveLeaflet(USER_ID, LEAFLET_ID, DEVICE_ID);

        InOrder order = inOrder(saveRepository, leafletRepository, eventWriter);
        order.verify(leafletRepository).incrementSaveCount(LEAFLET_ID);
        order.verify(saveRepository).saveAndFlush(any(LeafletSave.class));
        order.verify(eventWriter).writeSaveEvent(USER_ID, leaflet, LeafletEventType.SAVE, DEVICE_ID);
    }

    @Test
    void saveLeaflet_already_noop() {
        when(leafletRepository.findVisibleById(LEAFLET_ID, NOW)).thenReturn(Optional.of(leaflet));
        when(saveRepository.findByUser_IdAndLeaflet_Id(USER_ID, LEAFLET_ID))
                .thenReturn(Optional.of(LeafletSave.builder().leaflet(leaflet).user(user).build()));

        writer.saveLeaflet(USER_ID, LEAFLET_ID, DEVICE_ID);

        verify(saveRepository, never()).saveAndFlush(any());
        verify(leafletRepository, never()).incrementSaveCount(any());
        verifyNoInteractions(eventWriter);
    }

    @Test
    void saveLeaflet_duplicateOnInsert_propagatesSoTransactionRollsBack() {
        when(leafletRepository.findVisibleById(LEAFLET_ID, NOW)).thenReturn(Optional.of(leaflet));
        when(saveRepository.findByUser_IdAndLeaflet_Id(USER_ID, LEAFLET_ID)).thenReturn(Optional.empty());
        when(saveRepository.saveAndFlush(any(LeafletSave.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> writer.saveLeaflet(USER_ID, LEAFLET_ID, DEVICE_ID))
                .isInstanceOf(DataIntegrityViolationException.class);
        verifyNoInteractions(eventWriter);
    }

    @Test
    void saveLeaflet_notVisible_notFound() {
        when(leafletRepository.findVisibleById(LEAFLET_ID, NOW)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> writer.saveLeaflet(USER_ID, LEAFLET_ID, DEVICE_ID))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.LEAFLET_NOT_FOUND));
        verify(saveRepository, never()).saveAndFlush(any());
        verifyNoInteractions(eventWriter);
    }

    @Test
    void unsaveLeaflet_existing_deletesDecrementsAndLogs() {
        LeafletSave save = LeafletSave.builder().leaflet(leaflet).user(user).build();
        when(saveRepository.findByUser_IdAndLeaflet_Id(USER_ID, LEAFLET_ID)).thenReturn(Optional.of(save));
        when(saveRepository.deleteByUserIdAndLeafletId(USER_ID, LEAFLET_ID)).thenReturn(1);

        writer.unsaveLeaflet(USER_ID, LEAFLET_ID, DEVICE_ID);

        InOrder order = inOrder(saveRepository, leafletRepository, eventWriter);
        order.verify(saveRepository).deleteByUserIdAndLeafletId(USER_ID, LEAFLET_ID);
        order.verify(leafletRepository).decrementSaveCount(LEAFLET_ID);
        order.verify(eventWriter).writeSaveEvent(USER_ID, leaflet, LeafletEventType.UNSAVE, DEVICE_ID);
    }

    @Test
    void unsaveLeaflet_none_noop() {
        when(saveRepository.findByUser_IdAndLeaflet_Id(USER_ID, LEAFLET_ID)).thenReturn(Optional.empty());

        writer.unsaveLeaflet(USER_ID, LEAFLET_ID, DEVICE_ID);

        verify(saveRepository, never()).deleteByUserIdAndLeafletId(any(), any());
        verify(leafletRepository, never()).decrementSaveCount(any());
        verifyNoInteractions(eventWriter);
    }

    @Test
    void unsaveLeaflet_deletedConcurrently_noopWithoutDecrementOrEvent() {
        LeafletSave save = LeafletSave.builder().leaflet(leaflet).user(user).build();
        when(saveRepository.findByUser_IdAndLeaflet_Id(USER_ID, LEAFLET_ID)).thenReturn(Optional.of(save));
        when(saveRepository.deleteByUserIdAndLeafletId(USER_ID, LEAFLET_ID)).thenReturn(0);

        writer.unsaveLeaflet(USER_ID, LEAFLET_ID, DEVICE_ID);

        verify(leafletRepository, never()).decrementSaveCount(any());
        verifyNoInteractions(eventWriter);
    }

    @Test
    void unsaveLeaflet_expiredLeaflet_allowed() {
        LeafletSave save = LeafletSave.builder().leaflet(leaflet).user(user).build();
        when(saveRepository.findByUser_IdAndLeaflet_Id(USER_ID, LEAFLET_ID)).thenReturn(Optional.of(save));
        when(saveRepository.deleteByUserIdAndLeafletId(USER_ID, LEAFLET_ID)).thenReturn(1);

        writer.unsaveLeaflet(USER_ID, LEAFLET_ID, DEVICE_ID);

        verify(leafletRepository, never()).findVisibleById(any(), any());
        verify(leafletRepository).decrementSaveCount(LEAFLET_ID);
    }
}
