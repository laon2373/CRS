package kr.ac.deu.cse.crs.server.network;

import kr.ac.deu.cse.crs.server.core.domain.Reservation;
import kr.ac.deu.cse.crs.server.core.domain.Role;
import kr.ac.deu.cse.crs.server.core.domain.Status;
import kr.ac.deu.cse.crs.server.service.auth.AuthService;
import kr.ac.deu.cse.crs.server.service.reservation.ReservationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.Socket;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class ClientSessionTest {

    /*@Test
    @DisplayName("강의실 예약 현황 조회(VIEW_ROOM_RESERV) 패킷 파싱 및 응답 포맷 테스트")
    void viewRoomReservPacketTest() throws Exception {
        // 1. 클라이언트가 보낼 가짜 패킷 준비
        String dummyInput = "VIEW_ROOM_RESERV|공학관 101호,2026-06-10\n";
        ByteArrayInputStream in = new ByteArrayInputStream(dummyInput.getBytes("UTF-8"));
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        // 2. 가짜 소켓 생성 및 스트림 연결
        Socket mockSocket = Mockito.mock(Socket.class);
        Mockito.when(mockSocket.getInputStream()).thenReturn(in);
        Mockito.when(mockSocket.getOutputStream()).thenReturn(out);

        // 3. 비즈니스 로직 가짜 객체 세팅
        ReservationService mockService = Mockito.mock(ReservationService.class);

        // 3-1. 일반 예약(승인됨, 대기중) 리스트 조작
        Mockito.when(mockService.getReservations("공학관 101호", "DAILY", "2026-06-10", "TIME"))
                .thenReturn(Arrays.asList(
                        new Reservation("RES-1", "공학관 101호", "20223100", Role.STUDENT, "2026-06-10", "09:00-09:50", "스터디", 5, Status.APPROVED),
                        new Reservation("RES-2", "공학관 101호", "20223101", Role.STUDENT, "2026-06-10", "10:00-10:50", "회의", 10, Status.PENDING)
                ));

        // 3-2. 조교가 설정한 정규 강의 스케줄 조작
        Mockito.when(mockService.getBlockedPeriodsForDate("공학관 101호", "2026-06-10"))
                .thenReturn("13:00-13:50;14:00-14:50");

        // 4. ClientSession 실행
        AuthService mockAuthService = Mockito.mock(AuthService.class);
        ClientSession session = new ClientSession(mockSocket, mockService, mockAuthService);

        // 스레드 start() 대신 run()을 직접 호출하여 동기적으로 1바퀴만 돎
        session.run();

        // 5. 서버가 클라이언트로 쏜 응답을 문자열로 끄집어내서 검증
        String response = out.toString("UTF-8");

        System.out.println("서버가 클라이언트에게 보낸 최종 응답: " + response);

        // 6. 결과 검증
        assertTrue(response.contains("SUCCESS|"), "성공 응답 헤더(SUCCESS|)가 있어야 합니다.");
        assertTrue(response.contains("09:00-09:50,5"), "승인된 예약 건이 포함되어야 합니다.");
        assertTrue(response.contains("10:00-10:50,10"), "대기 중인 예약 건도 포함되어야 합니다.");
        assertTrue(response.contains("13:00-13:50,0"), "정규 강의는 대인원 예약 방지를 위해 인원 '0'으로 변환되어야 합니다.");
    }*/

    @Test
    @DisplayName("클라이언트 예약 취소(CANCEL) 통합 테스트 (void 메서드 완벽 대응)")
    void cancelReservationIntegrationTest() throws Exception {
        // 1. 클라이언트가 보낼 가짜 취소 패킷 2개 연속 준비
        String dummyInput = "CANCEL|RES-PENDING\n"
                + "CANCEL|RES-APPROVED\n";

        ByteArrayInputStream in = new ByteArrayInputStream(dummyInput.getBytes("UTF-8"));
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        // 2. 가짜 소켓 생성 및 입출력 스트림 연결
        Socket mockSocket = Mockito.mock(Socket.class);
        Mockito.when(mockSocket.getInputStream()).thenReturn(in);
        Mockito.when(mockSocket.getOutputStream()).thenReturn(out);

        // 3. 가짜 ReservationService 세팅
        ReservationService mockService = Mockito.mock(ReservationService.class);

        Mockito.doNothing().when(mockService).cancelReservation("RES-PENDING");
        Mockito.doNothing().when(mockService).cancelReservation("RES-APPROVED");

        // 4. 세션 실행
        AuthService mockAuthService = Mockito.mock(AuthService.class);
        ClientSession session = new ClientSession(mockSocket, mockService, mockAuthService);
        session.run();

        // 5. 서버가 클라이언트에게 쏜 최종 응답 텍스트 확인
        String response = out.toString("UTF-8");
        System.out.println("서버가 클라이언트에게 보낸 취소 응답:\n" + response);

        // 6. 결과 검증
        // 6-1. 클라이언트에게 성공 응답(SUCCESS)이 잘 내려갔는가?
        assertTrue(response.contains("SUCCESS"), "성공 응답 헤더가 포함되어야 합니다.");

        // 6-2. Service의 파라미터 1개짜리 메서드가 정확한 값으로 호출되었는가?
        Mockito.verify(mockService, Mockito.times(1)).cancelReservation("RES-PENDING");
        Mockito.verify(mockService, Mockito.times(1)).cancelReservation("RES-APPROVED");
    }
}