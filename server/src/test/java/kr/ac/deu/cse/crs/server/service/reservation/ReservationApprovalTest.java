package kr.ac.deu.cse.crs.server.service.reservation;

import kr.ac.deu.cse.crs.server.core.domain.Reservation;
import kr.ac.deu.cse.crs.server.core.repository.ClassroomRepository;
import kr.ac.deu.cse.crs.server.core.repository.ReservationRepository;
import kr.ac.deu.cse.crs.server.service.notification.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReservationApprovalTest {
    private ReservationRepository reservationRepoMock;
    private ClassroomRepository classroomRepoMock;
    private NotificationService notificationServiceMock;
    private ReservationService reservationService;
    private Reservation dummyReservation;
    private final String TEST_RES_ID = "RES-12345678";
    private final String STUDENT_ID = "20223112";

    @BeforeEach
    void setUp() {
        reservationRepoMock = mock(ReservationRepository.class);
        classroomRepoMock = mock(ClassroomRepository.class);
        notificationServiceMock = mock(NotificationService.class);
        
        reservationService = new ReservationService(reservationRepoMock, classroomRepoMock, notificationServiceMock);

        // Given: 조교가 클릭할 가짜 예약 객체 세팅
        dummyReservation = mock(Reservation.class);
        when(dummyReservation.getApplicantId()).thenReturn(STUDENT_ID);
        when(dummyReservation.getDate()).thenReturn("2026-06-10");
        when(dummyReservation.getTimeSlot()).thenReturn("14:00-16:00");
        
        // DB에서 해당 예약 ID를 찾으면 이 가짜 객체를 반환하도록 훈련
        when(reservationRepoMock.findById(TEST_RES_ID)).thenReturn(Optional.of(dummyReservation));
    }

    @Test
    @DisplayName("조교 예약 승인 시 상태 변경 메서드 정상 호출 확인")
    void 조교_예약_승인_테스트() {
        // When: 조교가 승인 버튼 클릭
        reservationService.approve(TEST_RES_ID);
        
        // Then: 예약 객체의 approve()가 호출되고 DB에 저장되었는지 검증
        verify(dummyReservation, times(1)).approve();
        verify(reservationRepoMock, times(1)).save(dummyReservation);
    }

    @Test
    @DisplayName("조교 예약 거절 시 상태 변경 메서드 정상 호출 확인")
    void 조교_예약_거절_테스트() {
        // When: 조교가 거절 버튼 클릭
        reservationService.reject(TEST_RES_ID);
        
        // Then: 예약 객체의 reject()가 호출되고 DB에 저장되었는지 검증
        verify(dummyReservation, times(1)).reject();
        verify(reservationRepoMock, times(1)).save(dummyReservation);
    }

    @Test
    @DisplayName("사유 동반 거절 시 내부 알림 큐(alertBox)에 메시지 적재 확인")
    void 조교_사유동반_거절_알림_테스트() {
        // Given: 구체적인 거절 사유
        String rejectReason = "해당 시간에 학과 정규 회의가 배정되었습니다.";
        
        // When: 사유 동반 거절 메서드 실행
        reservationService.rejectWithReason(TEST_RES_ID, rejectReason);
        
        // Then 1: 상태가 거절로 바뀌는지 확인
        verify(dummyReservation, times(1)).reject();
        
        // Then 2: 학생의 시스템 알림함(alertBox)에 사유가 포함된 메시지가 잘 담겼는지 확인
        List<String> alerts = reservationService.getAndClearAlerts(STUDENT_ID);
        assertFalse(alerts.isEmpty(), "알림 메시지가 큐에 적재되어야 합니다.");
        assertTrue(alerts.get(0).contains(rejectReason), "메시지에 거절 사유가 포함되어야 합니다.");
    }

    @Test
    @DisplayName("존재하지 않는 예약 ID로 요청 시 예외 발생 방어")
    void 잘못된_예약ID_요청_예외발생() {
        // Given: DB에 없는 이상한 ID 주입
        String invalidId = "UNKNOWN-ID";
        when(reservationRepoMock.findById(invalidId)).thenReturn(Optional.empty());

        // When & Then: 철벽 방어 예외 발생 확인
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            reservationService.approve(invalidId);
        });
        assertTrue(exception.getMessage().contains("요청된 ID: [" + invalidId + "]"));
    }
}