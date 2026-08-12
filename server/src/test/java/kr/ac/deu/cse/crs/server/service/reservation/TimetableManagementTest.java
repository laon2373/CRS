package kr.ac.deu.cse.crs.server.service.reservation;

import kr.ac.deu.cse.crs.server.core.repository.ClassroomRepository;
import kr.ac.deu.cse.crs.server.core.repository.ReservationRepository;
import kr.ac.deu.cse.crs.server.service.notification.NotificationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TimetableManagementTest {

    private ReservationService reservationService;

    @BeforeEach
    void setUp() {
        // Given: 시간표 관리는 외부 DB 의존성이 낮아 서비스 객체만 가볍게 초기화
        reservationService = new ReservationService(
                mock(ReservationRepository.class),
                mock(ClassroomRepository.class),
                mock(NotificationService.class)
        );
    }

    @Test
    @DisplayName("입력 규격 포맷 오류 시 예외 발생 방어")
    void 조교_정규강의_규격오류_예외발생() {
        // Given: 시간대 정보가 누락된 잘못된 포맷의 페이로드
        String invalidPayload = "ROOM-101,2026-06-10";

        // When & Then: 3개의 토큰(,)이 안 되면 차단되는지 검증
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            reservationService.addRegularLecture(invalidPayload);
        });
        assertTrue(exception.getMessage().contains("규격 오류"));
    }

    @Test
    @DisplayName("정상 규격 입력 시 메모리에 시간표 정상 등록")
    void 조교_정규강의_정상등록_테스트() {
        // Given: 올바른 규격의 페이로드
        String validPayload = "ROOM-101,2026-06-10,09:00-12:00";

        // When: 정규 강의 추가
        reservationService.addRegularLecture(validPayload);

        // Then: 전체 캐시를 조회하여 해당 강의가 정상 등록되었는지 검증
        String result = reservationService.getLecturePeriods("ROOM-101,dummy");
        assertTrue(result.contains("2026-06-10,09:00-12:00"));
    }

    @Test
    @DisplayName("특정 날짜의 차단된 시간대만 정확히 필터링되는지 검증")
    void 특정날짜_차단시간표_필터링_테스트() {
        // Given: 같은 강의실에 이틀 치 정규 강의 등록
        reservationService.addRegularLecture("ROOM-101,2026-06-10,09:00-12:00");
        reservationService.addRegularLecture("ROOM-101,2026-06-11,14:00-16:00");

        // When: 6월 10일자 차단 시간표만 추출 요청
        String blockedPeriods = reservationService.getBlockedPeriodsForDate("ROOM-101", "2026-06-10");

        // Then: 10일 시간(09:00-12:00)은 포함되고, 11일 시간은 없어야 함
        assertTrue(blockedPeriods.contains("09:00-12:00"));
        assertFalse(blockedPeriods.contains("14:00-16:00"));
    }
}