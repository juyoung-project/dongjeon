package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.leaflet.dto.LeafletEventRequest;
import app.dongjeon.domain.leaflet.entity.LeafletEventSource;
import app.dongjeon.domain.leaflet.entity.LeafletEventType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class LeafletEventServiceTest {

    private LeafletEventWriter writer;
    private LeafletEventService service;

    @BeforeEach
    void setUp() {
        writer = mock(LeafletEventWriter.class);
        service = new LeafletEventService(writer);
    }

    private LeafletEventRequest request(LeafletEventType type, LeafletEventSource source) {
        return new LeafletEventRequest(UUID.randomUUID(), 5, type, UUID.randomUUID(), source, null);
    }

    private void assertInvalid(LeafletEventRequest request) {
        assertThatThrownBy(() -> service.recordLeafletEvent(null, request))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.INVALID_REQUEST));
        verifyNoInteractions(writer);
    }

    @Test
    void recordLeafletEvent_allowedTypes_delegates() {
        for (LeafletEventType type : new LeafletEventType[]{LeafletEventType.VIEW, LeafletEventType.CALL,
                LeafletEventType.DIRECTIONS, LeafletEventType.URL_CLICK, LeafletEventType.SHARE}) {
            LeafletEventRequest request = request(type, LeafletEventSource.SEARCH);
            service.recordLeafletEvent(3, request);
            verify(writer).writeEvent(3, request);
        }
    }

    @Test
    void recordLeafletEvent_nullSource_delegates() {
        LeafletEventRequest request = request(LeafletEventType.VIEW, null);

        service.recordLeafletEvent(null, request);

        verify(writer).writeEvent(null, request);
    }

    @Test
    void recordLeafletEvent_saveType_badRequest() {
        assertInvalid(request(LeafletEventType.SAVE, null));
    }

    @Test
    void recordLeafletEvent_unsaveImpressionTypes_badRequest() {
        assertInvalid(request(LeafletEventType.UNSAVE, null));
        assertInvalid(request(LeafletEventType.IMPRESSION, null));
    }

    @Test
    void recordLeafletEvent_storePageSource_badRequest() {
        assertInvalid(request(LeafletEventType.VIEW, LeafletEventSource.STORE_PAGE));
    }

    @Test
    void recordLeafletEvent_shareLinkSource_delegates() {
        LeafletEventRequest request = request(LeafletEventType.VIEW, LeafletEventSource.SHARE_LINK);

        service.recordLeafletEvent(null, request);

        verify(writer).writeEvent(null, request);
    }

    @Test
    void recordLeafletEvent_uniqueViolation_treatedAsDuplicate() {
        LeafletEventRequest request = request(LeafletEventType.VIEW, null);
        doThrow(new DataIntegrityViolationException("Duplicate entry for key 'leaflet_events.uq_leaflet_events_event_id'"))
                .when(writer).writeEvent(null, request);

        assertThatCode(() -> service.recordLeafletEvent(null, request)).doesNotThrowAnyException();
    }

    @Test
    void recordLeafletEvent_otherIntegrityViolation_rethrown() {
        LeafletEventRequest request = request(LeafletEventType.VIEW, null);
        doThrow(new DataIntegrityViolationException("Column 'device_id' cannot be null"))
                .when(writer).writeEvent(null, request);

        assertThatThrownBy(() -> service.recordLeafletEvent(null, request))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
