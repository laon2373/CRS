package kr.ac.deu.cse.crs.server.service.reservation;

import kr.ac.deu.cse.crs.server.core.domain.Reservation;
import kr.ac.deu.cse.crs.server.core.domain.Role;
import kr.ac.deu.cse.crs.server.core.domain.Status;
import kr.ac.deu.cse.crs.server.core.repository.ClassroomRepository;
import kr.ac.deu.cse.crs.server.persistence.YamlReservationRepository;
import kr.ac.deu.cse.crs.server.service.notification.NotificationService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReservationForcedCancelIntegrationTest {

    private YamlReservationRepository realYamlRepository; 
    private ClassroomRepository classroomRepoMock; 
    private NotificationService notificationServiceMock;
    private ReservationService reservationService;

    private Reservation testRes;
    private final String STUDENT_ID = "20223112";

    @BeforeEach
    void setUp() {
        realYamlRepository = new YamlReservationRepository(); 
        classroomRepoMock = mock(ClassroomRepository.class);
        notificationServiceMock = mock(NotificationService.class);
        
        reservationService = new ReservationService(realYamlRepository, classroomRepoMock, notificationServiceMock);

        // Given: 실제 파일(DB)에 저장할 단일 승인(APPROVED) 예약 객체 생성
        testRes = new Reservation("RES-INT-001", "ROOM-101", STUDENT_ID, Role.STUDENT, "2026-06-10", "10:00-12:00", "학습", 5, Status.APPROVED);
        realYamlRepository.save(testRes);
    }

    @AfterEach
    void tearDown() {
        // 쓰레기 데이터 정리
        realYamlRepository.deleteById(testRes.getReservationId());
    }

    @Test
    @DisplayName("통합: 조교가 단일 예약을 강제 취소 시 영속성 상태 갱신 및 알림 연동 검증")
    void 단일예약_강제취소_통합_테스트() {
        // Given: 조교가 선택한 단일 대상 ID 및 사유
        String targetId = testRes.getReservationId();
        String cancelReason = "긴급 기자재 점검으로 인한 취소";

        // When: 서비스의 상태 변경 로직(강제 거절) 1회 실행
        reservationService.rejectWithReason(targetId, cancelReason);

        // Then 1: 영속성 I/O 갱신 검증 - 진짜 YAML 파일에서 상태가 REJECTED로 덮어써졌는지 확인
        Optional<Reservation> result = realYamlRepository.findById(targetId);
        assertTrue(result.isPresent());
        assertEquals(Status.REJECTED, result.get().getStatus(), "예약이 거절 상태로 갱신되어야 함");

        // Then 2: 알림 파이프라인 연동 검증 - 큐(alertBox)에 학생용 사유 메시지 적재 확인
        List<String> alerts = reservationService.getAndClearAlerts(STUDENT_ID);
        assertEquals(1, alerts.size(), "알림 메시지가 1개 적재되어야 함");
        assertTrue(alerts.get(0).contains(cancelReason), "메시지에 취소 사유가 포함되어야 함");
    }
}