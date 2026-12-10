package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.leaflet.dto.LeafletEventRequest;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletEvent;
import app.dongjeon.domain.leaflet.entity.LeafletEventSource;
import app.dongjeon.domain.leaflet.entity.LeafletEventType;
import app.dongjeon.domain.leaflet.entity.Platform;
import app.dongjeon.domain.leaflet.repository.LeafletEventRepository;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.store.entity.Store;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class LeafletEventWriterTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 12, 0);
    private static final LocalDateTime TODAY_START = LocalDateTime.of(2026, 12, 10, 0, 0);
    private static final int LEAFLET_ID = 5;
    private static final int STORE_ID = 7;

    private LeafletEventRepository eventRepository;
    private LeafletRepository leafletRepository;
    private LeafletEventWriter writer;
    private Leaflet leaflet;
    private final UUID eventId = UUID.randomUUID();
    private final UUID deviceId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        eventRepository = mock(LeafletEventRepository.class);
        leafletRepository = mock(LeafletRepository.class);
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        writer = new LeafletEventWriter(eventRepository, leafletRepository, clock);

        Store store = Store.builder().name("가게").build();
        ReflectionTestUtils.setField(store, "id", STORE_ID);
        leaflet = Leaflet.builder().store(store).title("전단").build();
        ReflectionTestUtils.setField(leaflet, "id", LEAFLET_ID);
        when(leafletRepository.findVisibleById(LEAFLET_ID, NOW)).thenReturn(Optional.of(leaflet));
    }

    private LeafletEventRequest request(LeafletEventType type, Integer distanceM) {
        return new LeafletEventRequest(eventId, LEAFLET_ID, type, deviceId, LeafletEventSource.HOME, distanceM);
    }

    private LeafletEvent savedEvent() {
        ArgumentCaptor<LeafletEvent> captor = ArgumentCaptor.forClass(LeafletEvent.class);
        verify(eventRepository).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    @Test
    void writeEvent_view_firstToday_incrementsAndSaves() {
        when(eventRepository.existsByLeafletIdAndDeviceIdAndEventTypeAndOccurredAtGreaterThanEqual(
                LEAFLET_ID, deviceId.toString(), LeafletEventType.VIEW, TODAY_START)).thenReturn(false);

        writer.writeEvent(null, request(LeafletEventType.VIEW, null));

        verify(leafletRepository).incrementViewCount(LEAFLET_ID);
        assertThat(savedEvent().getEventType()).isEqualTo(LeafletEventType.VIEW);
    }

    @Test
    void writeEvent_view_againToday_savesWithoutIncrement() {
        when(eventRepository.existsByLeafletIdAndDeviceIdAndEventTypeAndOccurredAtGreaterThanEqual(
                LEAFLET_ID, deviceId.toString(), LeafletEventType.VIEW, TODAY_START)).thenReturn(true);

        writer.writeEvent(null, request(LeafletEventType.VIEW, null));

        verify(leafletRepository, never()).incrementViewCount(any());
        savedEvent();
    }

    @Test
    void writeEvent_call_noIncrement() {
        writer.writeEvent(null, request(LeafletEventType.CALL, null));

        verify(leafletRepository, never()).incrementViewCount(any());
        verify(eventRepository, never())
                .existsByLeafletIdAndDeviceIdAndEventTypeAndOccurredAtGreaterThanEqual(any(), anyString(), any(), any());
        savedEvent();
    }

    @Test
    void writeEvent_duplicateEventId_noop() {
        when(eventRepository.existsByEventId(eventId.toString())).thenReturn(true);

        writer.writeEvent(null, request(LeafletEventType.VIEW, null));

        verify(eventRepository, never()).saveAndFlush(any());
        verifyNoInteractions(leafletRepository);
    }

    @Test
    void writeEvent_notVisible_notFound() {
        when(leafletRepository.findVisibleById(eq(LEAFLET_ID), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> writer.writeEvent(null, request(LeafletEventType.VIEW, null)))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.LEAFLET_NOT_FOUND));
        verify(eventRepository, never()).saveAndFlush(any());
        verify(leafletRepository, never()).incrementViewCount(any());
    }

    @Test
    void writeEvent_distanceRoundedTo100_andOutOfRangeNull() {
        writer.writeEvent(null, request(LeafletEventType.CALL, 1249));
        assertThat(savedEvent().getDistanceM()).isEqualTo(1200);
    }

    @Test
    void writeEvent_distanceAbove65535_null() {
        writer.writeEvent(null, request(LeafletEventType.CALL, 70000));
        assertThat(savedEvent().getDistanceM()).isNull();
    }

    @Test
    void writeEvent_negativeDistance_null() {
        writer.writeEvent(null, request(LeafletEventType.CALL, -5));
        assertThat(savedEvent().getDistanceM()).isNull();
    }

    @Test
    void writeEvent_loggedIn_setsUserId() {
        writer.writeEvent(3, request(LeafletEventType.CALL, null));
        assertThat(savedEvent().getUserId()).isEqualTo(3);
    }

    @Test
    void writeEvent_setsStoreIdAndPlatformWeb() {
        writer.writeEvent(null, request(LeafletEventType.CALL, null));

        LeafletEvent event = savedEvent();
        assertThat(event.getStoreId()).isEqualTo(STORE_ID);
        assertThat(event.getPlatform()).isEqualTo(Platform.WEB);
        assertThat(event.getEventId()).isEqualTo(eventId.toString());
        assertThat(event.getDeviceId()).isEqualTo(deviceId.toString());
        assertThat(event.getLeafletId()).isEqualTo(LEAFLET_ID);
        assertThat(event.getSource()).isEqualTo(LeafletEventSource.HOME);
        assertThat(event.getUserId()).isNull();
    }

    @Test
    void writeSaveEvent_savesWithServerEventId() {
        String device = deviceId.toString();

        writer.writeSaveEvent(3, leaflet, LeafletEventType.SAVE, device);

        LeafletEvent event = savedEvent();
        assertThat(event.getEventType()).isEqualTo(LeafletEventType.SAVE);
        assertThat(event.getUserId()).isEqualTo(3);
        assertThat(event.getStoreId()).isEqualTo(STORE_ID);
        assertThat(event.getLeafletId()).isEqualTo(LEAFLET_ID);
        assertThat(event.getDeviceId()).isEqualTo(device);
        assertThat(event.getPlatform()).isEqualTo(Platform.WEB);
        assertThat(UUID.fromString(event.getEventId())).isNotNull();
        verifyNoMoreInteractions(leafletRepository);
    }
}
