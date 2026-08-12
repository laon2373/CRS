package kr.ac.deu.cse.crs.server.service.reservation;

import kr.ac.deu.cse.crs.server.core.domain.Classroom;
import kr.ac.deu.cse.crs.server.core.domain.Reservation;
import kr.ac.deu.cse.crs.server.core.domain.Role;
import kr.ac.deu.cse.crs.server.core.domain.Status;
import kr.ac.deu.cse.crs.server.core.repository.ClassroomRepository;
import kr.ac.deu.cse.crs.server.core.repository.ReservationRepository;
import kr.ac.deu.cse.crs.server.service.notification.NotificationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProfessorReservationTest {

    private ReservationRepository reservationRepoMock;
    private ClassroomRepository classroomRepoMock;
    private NotificationService notificationServiceMock;
    private ReservationService reservationService;

    private final String TEST_ROOM = "ROOM-101";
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
    @DisplayName("교수 3시간 초과 예약 시도 시 차단")
    void 교수_3시간_초과_예외발생() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            reservationService.makeReservation(TEST_ROOM, "PROF-01", Role.PROFESSOR, futureDate, "13:00-17:00", "보강", 15);
        });
        assertTrue(exception.getMessage().contains("교수 예약 가능 시간은 최대 3시간"));
    }

    @Test
    @DisplayName("기존 확정된 다른 교수 예약과 중복 시 차단")
    void 교수_기존예약_중복_예외발생() {
        Reservation existingProfRes = mock(Reservation.class);
        when(existingProfRes.getClassroomId()).thenReturn(TEST_ROOM);
        when(existingProfRes.getDate()).thenReturn(futureDate);
        when(existingProfRes.getTimeSlot()).thenReturn("14:00-16:00");
        when(existingProfRes.getApplicantRole()).thenReturn(Role.PROFESSOR);
        when(existingProfRes.getStatus()).thenReturn(Status.APPROVED);

        when(reservationRepoMock.findAll()).thenReturn(List.of(existingProfRes));

        Exception exception = assertThrows(Exception.class, () -> {
            reservationService.makeReservation(TEST_ROOM, "PROF-02", Role.PROFESSOR, futureDate, "15:00-17:00", "세미나", 10);
        });
        assertTrue(exception.getMessage().contains("이미 다른 교수님의 확정된 예약"));
        assertTrue(exception.getMessage().contains("시간이 중복됩니다"));
    }
}