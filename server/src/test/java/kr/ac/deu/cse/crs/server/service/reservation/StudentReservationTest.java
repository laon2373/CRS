package kr.ac.deu.cse.crs.server.service.reservation;

import kr.ac.deu.cse.crs.server.core.domain.Classroom;
import kr.ac.deu.cse.crs.server.core.domain.Role;
import kr.ac.deu.cse.crs.server.core.repository.ClassroomRepository;
import kr.ac.deu.cse.crs.server.core.repository.ReservationRepository;
import kr.ac.deu.cse.crs.server.service.notification.NotificationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentReservationTest {

    private ReservationRepository reservationRepoMock;
    private ClassroomRepository classroomRepoMock;
    private NotificationService notificationServiceMock;
    private ReservationService reservationService;

    private final String TEST_ROOM = "ROOM-101";
    private final String MY_STUDENT_ID = "20223112";
    private String futureDate;

    @BeforeEach
    void setUp() {
        reservationRepoMock = mock(ReservationRepository.class);
        classroomRepoMock = mock(ClassroomRepository.class);
        notificationServiceMock = mock(NotificationService.class);
        reservationService = new ReservationService(reservationRepoMock, classroomRepoMock, notificationServiceMock);
        futureDate = LocalDate.now().plusDays(1).toString();

        Classroom dummyRoom = mock(Classroom.class);
        when(dummyRoom.getMaxCapacity()).thenReturn(40);
        when(classroomRepoMock.findById(TEST_ROOM)).thenReturn(Optional.of(dummyRoom));
    }

    @Test
    @DisplayName("당일 또는 과거 날짜 예약 시도 시 차단")
    void 학생_당일예약_불가_예외발생() {
        String todayDate = LocalDate.now().toString();
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            reservationService.makeReservation(TEST_ROOM, MY_STUDENT_ID, Role.STUDENT, todayDate, "14:00-15:00", "개인 학습", 10);
        });
        assertTrue(exception.getMessage().contains("당일 예약 불가"));
    }

    @Test
    @DisplayName("수용 인원의 50% 초과 예약 시도 시 차단")
    void 학생_수용인원_50프로_초과_예외발생() {
        int overCapacity = 21;
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            reservationService.makeReservation(TEST_ROOM, MY_STUDENT_ID, Role.STUDENT, futureDate, "14:00-15:00", "조별 학습", overCapacity);
        });
        assertTrue(exception.getMessage().contains("실제 수용 가능 인원은"));
    }

    @Test
    @DisplayName("학생 2시간 초과 예약 시도 시 차단")
    void 학생_2시간_초과_예외발생() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            reservationService.makeReservation(TEST_ROOM, MY_STUDENT_ID, Role.STUDENT, futureDate, "14:00-17:00", "개인 학습", 10);
        });
        assertTrue(exception.getMessage().contains("학생 예약 가능 시간은 최대 2시간"));
    }

    @Test
    @DisplayName("정규 강의/학사 일정과 시간 겹침 시 차단")
    void 학생_정규강의_겹침_예외발생() {
        reservationService.addRegularLecture(TEST_ROOM + "," + futureDate + ",14:00-16:00");
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            reservationService.makeReservation(TEST_ROOM, MY_STUDENT_ID, Role.STUDENT, futureDate, "15:00-17:00", "개인 학습", 10);
        });
        assertTrue(exception.getMessage().contains("정규 강의 또는 학사 일정"));
        assertTrue(exception.getMessage().contains("선점되어 있어 예약이 불가능합니다"));
    }
}