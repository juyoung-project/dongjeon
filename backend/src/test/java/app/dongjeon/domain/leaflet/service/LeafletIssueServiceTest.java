package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.leaflet.dto.LeafletIssueCreateRequest;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletIssue;
import app.dongjeon.domain.leaflet.entity.LeafletIssueReason;
import app.dongjeon.domain.leaflet.entity.LeafletIssueStatus;
import app.dongjeon.domain.leaflet.repository.LeafletIssueRepository;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LeafletIssueServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 12, 0);
    private static final int LEAFLET_ID = 3;
    private static final String DEVICE_ID = "6F1D2C3E-1A2B-4C5D-8E9F-0A1B2C3D4E5F";
    private static final String NORMALIZED_DEVICE_ID = "6f1d2c3e-1a2b-4c5d-8e9f-0a1b2c3d4e5f";

    private LeafletIssueRepository issueRepository;
    private LeafletRepository leafletRepository;
    private LeafletIssueService service;
    private Leaflet leaflet;

    @BeforeEach
    void setUp() {
        issueRepository = mock(LeafletIssueRepository.class);
        leafletRepository = mock(LeafletRepository.class);
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new LeafletIssueService(issueRepository, leafletRepository, clock);

        leaflet = Leaflet.builder().title("제목").build();
        ReflectionTestUtils.setField(leaflet, "id", LEAFLET_ID);
        when(leafletRepository.findVisibleById(LEAFLET_ID, NOW)).thenReturn(Optional.of(leaflet));
    }

    private LeafletIssue savedIssue() {
        ArgumentCaptor<LeafletIssue> captor = ArgumentCaptor.forClass(LeafletIssue.class);
        verify(issueRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void createIssue_savesWithUserAndDevice() {
        service.createIssue(7, LEAFLET_ID, DEVICE_ID,
                new LeafletIssueCreateRequest(LeafletIssueReason.FALSE_INFO, "가격이 달라요"));

        LeafletIssue issue = savedIssue();
        assertThat(issue.getLeaflet()).isSameAs(leaflet);
        assertThat(issue.getUserId()).isEqualTo(7);
        assertThat(issue.getDeviceId()).isEqualTo(NORMALIZED_DEVICE_ID);
        assertThat(issue.getReasonCode()).isEqualTo(LeafletIssueReason.FALSE_INFO);
        assertThat(issue.getDetail()).isEqualTo("가격이 달라요");
        assertThat(issue.getStatus()).isEqualTo(LeafletIssueStatus.RECEIVED);
    }

    @Test
    void createIssue_savesAnonymous() {
        service.createIssue(null, LEAFLET_ID, DEVICE_ID,
                new LeafletIssueCreateRequest(LeafletIssueReason.CLOSED, null));

        assertThat(savedIssue().getUserId()).isNull();
    }

    @Test
    void createIssue_rejectsInvisibleLeaflet() {
        when(leafletRepository.findVisibleById(LEAFLET_ID, NOW)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createIssue(null, LEAFLET_ID, DEVICE_ID,
                new LeafletIssueCreateRequest(LeafletIssueReason.CLOSED, null)))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.LEAFLET_NOT_FOUND);
        verify(issueRepository, never()).save(any());
    }

    @Test
    void createIssue_requiresDetailForEtc() {
        for (String detail : new String[]{null, "   "}) {
            assertThatThrownBy(() -> service.createIssue(null, LEAFLET_ID, DEVICE_ID,
                    new LeafletIssueCreateRequest(LeafletIssueReason.ETC, detail)))
                    .isInstanceOf(ApiException.class)
                    .extracting("errorType").isEqualTo(ErrorType.ISSUE_DETAIL_REQUIRED);
        }
        verify(issueRepository, never()).save(any());
    }

    @Test
    void createIssue_blankDetailStoredAsNull() {
        service.createIssue(null, LEAFLET_ID, DEVICE_ID,
                new LeafletIssueCreateRequest(LeafletIssueReason.CLOSED, "  "));

        assertThat(savedIssue().getDetail()).isNull();
    }

    @Test
    void createIssue_rejectsDuplicateEvenAfterHandled() {
        when(issueRepository.existsByLeaflet_IdAndDeviceId(LEAFLET_ID, NORMALIZED_DEVICE_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.createIssue(null, LEAFLET_ID, DEVICE_ID,
                new LeafletIssueCreateRequest(LeafletIssueReason.CLOSED, null)))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.ISSUE_ALREADY_REPORTED);
        verify(issueRepository, never()).save(any());
    }

    @Test
    void createIssue_rejectsInvalidDeviceId() {
        assertThatThrownBy(() -> service.createIssue(null, LEAFLET_ID, "1-1-1-1-1",
                new LeafletIssueCreateRequest(LeafletIssueReason.CLOSED, null)))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.INVALID_REQUEST);
    }
}
