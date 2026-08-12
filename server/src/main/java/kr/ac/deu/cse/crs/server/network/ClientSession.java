package kr.ac.deu.cse.crs.server.network;

import kr.ac.deu.cse.crs.server.core.domain.Classroom;
import kr.ac.deu.cse.crs.server.core.domain.Equipment;
import kr.ac.deu.cse.crs.server.core.domain.Role;
import kr.ac.deu.cse.crs.server.core.domain.User;
import kr.ac.deu.cse.crs.server.service.auth.AuthService;
import kr.ac.deu.cse.crs.server.service.reservation.ReservationService;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * ---------------------------------------------------------------------------
 * @Class       ClientSession
 * @Description 클라이언트별 전용 소켓 연결을 유지하고, 인입되는 패킷(명령어)을 
 * 파싱하여 적절한 비즈니스 서비스 레이어로 라우팅하는 세션 핸들러 클래스입니다.
 * @ThreadSafe  Runnable 구현을 통해 다중 스레드 환경에서 독립적으로 실행됩니다.
 * ---------------------------------------------------------------------------
 */
public class ClientSession implements Runnable {
    
    private final Socket socket;
    private final ReservationService reservationService;
    private final AuthService authService;
    
    /** 현재 세션에 인증 성공한 사용자 ID (Null일 경우 미인증 상태를 의미) */
    private String loggedInUserId = null;

    /**
     * 기본 생성자 (의존성 주입)
     * @param socket             클라이언트 연결 소켓 객체
     * @param reservationService 강의실 예약 관련 비즈니스 로직 서비스 인터페이스
     * @param authService        회원 인증/가입 관련 비즈니스 로직 서비스 인터페이스
     */
    public ClientSession(Socket socket, ReservationService reservationService, AuthService authService) {
        this.socket = socket;
        this.reservationService = reservationService;
        this.authService = authService;
    }

    /**
     * 클라이언트 소켓의 입력 스트림을 상시 모니터링하며 패킷을 처리하는 메인 루프입니다.
     */
    @Override
    public void run() {
        // [Resource Management] AutoCloseable을 활용한 소켓 I/O 스트림의 안전한 자원 해제 보장
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
             PrintWriter writer = new PrintWriter(socket.getOutputStream(), true)) {
             
            String inputLine;
            // [Connection Loop] 클라이언트가 연결을 끊거나 개행 문자(\n)가 포함된 패킷을 보낼 때까지 대기
            while ((inputLine = reader.readLine()) != null) {
                System.out.println("[SERVER 수신 Log] Raw Packet: " + inputLine);
                
                // [Packet Parsing] 프로토콜 규칙에 따라 명령어(Command)와 데이터(Payload) 분리
                // 포맷 예시: "COMMAND|payload_data" (limit=2 설정으로 데이터 내부 파이프라인 보존)
                String[] tokens = inputLine.split("\\|", 2);
                String command = tokens[0];
                String payload = tokens.length > 1 ? tokens[1] : "";
                
                try {
                    switch (command) {
                        
                        /**
                         * [1] 회원가입 프로세스
                         * @Protocol  SIGNUP|아이디,비밀번호,이름
                         * @Response  SUCCESS|회원가입이 완료되었습니다. 또는 FAIL|에러코드
                         */
                        case "SIGNUP":
                            String[] signUpData = payload.split(",");
                            if (signUpData.length < 3) { 
                                writer.println("FAIL|회원가입 정보 입력 누락"); 
                                break; 
                            }
                            
                            String signUpId = signUpData[0].trim();
                            String signUpPw = signUpData[1].trim();
                            String signUpName = signUpData[2].trim();
                            
                            // 비즈니스 레이어 가입 요청 진행 (성공 시 null 반환받음)
                            var signUpError = authService.signUp(signUpId, signUpPw, signUpName);
                            
                            if (signUpError == null) {
                                writer.println("SUCCESS|회원가입이 완료되었습니다.");
                            } else {
                                // 도메인 에러(Enum) 명칭을 그대로 전달하여 클라이언트 측 예외 핸들링 유도
                                writer.println("FAIL|" + signUpError); 
                            }
                            break;

                        /**
                         * [2] 사용자 인증 프로세스
                         * @Protocol  LOGIN|아이디,비밀번호
                         * @Response  SUCCESS|권한레벨(PROFESSOR/STUDENT 등) 또는 FAIL|로그인 실패
                         */
                        case "LOGIN":
                            String[] lData = payload.split(",");
                            if (lData.length < 2) { 
                                writer.println("FAIL|정보 입력 누락"); 
                                break; 
                            }
                            
                            User session = authService.login(lData[0], lData[1]);
                            if (session == null) { 
                                writer.println("FAIL|로그인 실패"); 
                            } else {
                                this.loggedInUserId = session.getId();
                                // 브로드캐스팅 및 실시간 알림을 위한 글로벌 매니저에 세션 등록
                                SessionManager.addSession(this.loggedInUserId, writer);
                                writer.println("SUCCESS|" + session.getRole().name());
                            }
                            break;
                            
                        /**
                         * [3] 조교 - 강의실 예약 승인 처리
                         * @Protocol  ASSISTANT_APPROVE|예약ID
                         * @Response  SUCCESS|예약 승인 완료
                         */
                        case "ASSISTANT_APPROVE":
                            // ID 매칭 실패 방지를 위한 공백 제거(Trim) 전처리 적용
                            reservationService.approve(payload.trim()); 
                            writer.println("SUCCESS|예약 승인 완료"); 
                            break;
                            
                        /**
                         * [4] 조교 - 강의실 예약 반려 처리 (거절 사유 포함 유무 분기)
                         * @Protocol  ASSISTANT_REJECT|예약ID 또는 ASSISTANT_REJECT|예약ID|반려사유
                         * @Response  SUCCESS|예약 반려 완료
                         */
                        case "ASSISTANT_REJECT":
                            String[] rejectTokens = payload.split("\\|", 2);
                            if (rejectTokens.length == 2) {
                                // 사유가 명시된 경우 사유 적재 로직 호출
                                reservationService.rejectWithReason(rejectTokens[0].trim(), rejectTokens[1].trim());
                            } else {
                                // 사유가 없는 경우 일반 거절 로직 호출
                                reservationService.reject(payload.trim()); 
                            }
                            writer.println("SUCCESS|예약 반려 완료"); 
                            break;
                            
                        /**
                         * [5] 사용자 - 일반 예약 취소 처리
                         * @Protocol  CANCEL|예약ID
                         * @Response  SUCCESS|예약 취소 완료
                         */
                        case "CANCEL":
                            reservationService.cancelReservation(payload.trim()); 
                            writer.println("SUCCESS|예약 취소 완료"); 
                            break;

                        /**
                         * [6] 사용자 - 신규 예약 등록 프로세스
                         * @Protocol  RESERVE|강의실ID,신청자ID,신분權限,날짜,시간대,목적,인원수
                         * @Response  SUCCESS|교수 예약 승인(APPROVED) 또는 SUCCESS|학생 접수(PENDING)
                         */
                        case "RESERVE":
                            String[] rData = payload.split(",");
                            if (rData.length < 7) { 
                                writer.println("FAIL|예약 정보 누락"); 
                                break; 
                            }
                            
                            Role role = Role.valueOf(rData[2].trim());
                            reservationService.makeReservation(
                                rData[0].trim(), rData[1].trim(), role, rData[3].trim(), 
                                rData[4].trim(), rData[5].trim(), Integer.parseInt(rData[6].trim())
                            );
                            
                            // 교수 등급은 즉시 선점 확정 처리가 이루어지므로 응답 메시지 차별화
                            writer.println(role == Role.PROFESSOR ? "SUCCESS|교수 예약 승인(APPROVED)" : "SUCCESS|학생 접수(PENDING)");
                            break;

                        /**
                         * [7] 알림 센터 조회 프로세스
                         * @Protocol  CHECK_ALERTS|사용자ID
                         * @Response  SUCCESS|EMPTY 또는 SUCCESS|알림메시지1@@알림메시지2...
                         */
                        case "CHECK_ALERTS":
                            List<String> alerts = reservationService.getAndClearAlerts(payload.trim());
                            writer.println(alerts.isEmpty() ? "SUCCESS|EMPTY" : "SUCCESS|" + String.join("@@", alerts));
                            break;

                        /**
                         * [8] 강의실별 예약 현황 타임테이블 조회 프로세스
                         * @Protocol  VIEW_ROOM_RESERV|강의실ID,조회날짜
                         * @Response  SUCCESS|EMPTY 또는 SUCCESS|시간대,인원수;시간대,인원수...
                         */
                        case "VIEW_ROOM_RESERV":
                            String[] vData = payload.split(",");
                            if (vData.length < 2) { 
                                writer.println("FAIL|조회 정보 누락"); 
                                break; 
                            }
                            String targetClassroom = vData[0].trim();
                            String targetDate = vData[1].trim();
                            
                            List<kr.ac.deu.cse.crs.server.core.domain.Reservation> dailyList = 
                                    reservationService.getReservations(targetClassroom, "DAILY", targetDate, "TIME");
                            
                            // [Data Filter] 유효한 예약 내역(APPROVED, PENDING)만 스트림 파이프라인으로 추출 및 문자열 결합
                            List<String> resEntries = dailyList.stream()
                                    .filter(r -> r.getStatus() == kr.ac.deu.cse.crs.server.core.domain.Status.APPROVED || 
                                                 r.getStatus() == kr.ac.deu.cse.crs.server.core.domain.Status.PENDING)
                                    .map(r -> r.getTimeSlot() + "," + r.getAttendeeCount()) 
                                    .collect(Collectors.toCollection(ArrayList::new));
                                    
                            // [Business Policy] 조교가 등록한 정규 강의 및 학사 일정 차단 스케줄을 조회하여 추가
                            String blockedSlots = reservationService.getBlockedPeriodsForDate(targetClassroom, targetDate);
                            if (!blockedSlots.isEmpty()) {
                                for (String slot : blockedSlots.split(";")) {
                                    // 대인원 차단 효과를 주기 위해 인원수를 0으로 마킹하여 예약 컴포넌트 비활성화 유도
                                    resEntries.add(slot.trim() + ",0"); 
                                }
                            }
                            
                            String resData = String.join(";", resEntries);
                            writer.println("SUCCESS|" + (resData.isEmpty() ? "EMPTY" : resData));
                            break;

                        /**
                         * [9] 메타데이터 로드 프로세스 (UI 빌더 컴포넌트용 초기 건물/기자재 리스트 검색)
                         * @Protocol  GET_METADATA|
                         * @Response  SUCCESS|데이터컨텐츠
                         */
                        case "GET_METADATA":
                            writer.println("SUCCESS|" + reservationService.getFilterMetadata()); 
                            break;

                        /**
                         * [10] 복합 조건 기반 강의실 실시간 검색 프로세스
                         * @Protocol  SEARCH_ROOM|건물명|기자재1,기자재2...
                         * @Response  SUCCESS|EMPTY 또는 SUCCESS|건물,호수,수용인원,기자재목록@...
                         */
                        case "SEARCH_ROOM":
                            String[] sData = payload.split("\\|");
                            List<String> targetEquipments = sData.length > 1 && !sData[1].equals("NONE") ? 
                                    Arrays.asList(sData[1].split(",")) : new ArrayList<>();
                                    
                            List<Classroom> results = reservationService.searchClassrooms(sData[0].trim(), targetEquipments);
                            if (results.isEmpty()) {
                                writer.println("SUCCESS|EMPTY");
                            } else {
                                String responseData = results.stream().map(c -> c.getBuilding() + "," + c.getRoomNumber() + "," + c.getMaxCapacity() + "명," + 
                                        (c.getEquipments().isEmpty() ? "없음" : c.getEquipments().stream().map(Equipment::getName).collect(Collectors.joining(" / "))))
                                        .collect(Collectors.joining("@"));
                                writer.println("SUCCESS|" + responseData);
                            }
                            break;

                        /**
                         * [11] 내 예약 정보 조회 프로세스 (이용 기간 만료 상태 실시간 동적 전이 포함)
                         * @Protocol  VIEW_RESERVATIONS|조회타입|검색키워드|날짜조건|정렬기준
                         * @Response  SUCCESS|EMPTY 또는 SUCCESS|예약ID,강의실ID,신청자ID,권한,날짜,시간대,상태@...
                         */
                        case "VIEW_RESERVATIONS":
                            String[] vrData = payload.split("\\|");
                            List<kr.ac.deu.cse.crs.server.core.domain.Reservation> list = 
                                    reservationService.getReservations(vrData[0].trim(), vrData[1].trim(), vrData[2].trim(), vrData[3].trim());
                                    
                            if (list.isEmpty()) {
                                writer.println("SUCCESS|EMPTY");
                            } else {
                                // [Dynamic State Transition] 현재 시각과 연산하여 과거 데이터의 상태를 EXPIRED로 동적 가공
                                String responseData = list.stream().map(r -> {
                                    String statusStr = r.getStatus().name();
                                    try {
                                        LocalDate resDate = LocalDate.parse(r.getDate());
                                        String[] times = r.getTimeSlot().split("-");
                                        LocalTime endTime = LocalTime.parse(times[1].trim());
                                        LocalDateTime endDateTime = LocalDateTime.of(resDate, endTime);
                                        
                                        // 예약 마감 시간이 현재 시각을 지났다면 상태값 오버라이딩
                                        if (LocalDateTime.now().isAfter(endDateTime)) {
                                            if (r.getStatus() == kr.ac.deu.cse.crs.server.core.domain.Status.PENDING || 
                                                r.getStatus() == kr.ac.deu.cse.crs.server.core.domain.Status.APPROVED) {
                                                statusStr = "EXPIRED";
                                            }
                                        }
                                    } catch (Exception e) {
                                        // 날짜 포맷 파싱 에러 발생 시 상태 값 변환 없이 기존 데이터 유지 보장
                                    }
                                    return r.getReservationId() + "," + r.getClassroomId() + "," + r.getApplicantId() + "," + 
                                           r.getApplicantRole().name() + "," + r.getDate() + "," + r.getTimeSlot() + "," + statusStr;
                                }).collect(Collectors.joining("@"));
                                writer.println("SUCCESS|" + responseData);
                            }
                            break;

                        /**
                         * [12] 조교 - 정규 강의 및 학사일정 차단 스케줄 등록 프로세스
                         * @Protocol  ADD_LECTURE|강의실ID,차단구간타임 등
                         * @Response  SUCCESS|정규 강의 등록 완료
                         */
                        case "ADD_LECTURE":
                            reservationService.addRegularLecture(payload.trim());
                            writer.println("SUCCESS|정규 강의 등록 완료");
                            break;

                        /**
                         * [13] 조교 - 등록된 정규 강의 목록 조회 프로세스
                         * @Protocol  GET_LECTURE|강의실ID
                         * @Response  SUCCESS|EMPTY 또는 SUCCESS|등록된스케줄문자열
                         */
                        case "GET_LECTURE":
                            String blockedPeriods = reservationService.getLecturePeriods(payload.trim());
                            writer.println("SUCCESS|" + (blockedPeriods.isEmpty() ? "EMPTY" : blockedPeriods));
                            break;

                        /**
                         * [Default Case] 사전에 약속되지 않은 명령어가 유입될 경우 예외 처리 라우팅
                         */
                        default:
                            writer.println("FAIL|알 수 없는 명령어입니다."); 
                            break;
                    }
                } catch(Exception e) {
                    // 비즈니스 로직 단에서 발생한 예외 메시지를 그대로 클라이언트에 바인딩하여 Alert 출력 유도
                    writer.println("FAIL|" + e.getMessage()); 
                }
            }
        } catch (IOException e) {
            System.err.println("[SOCKET ERROR] 세션 I/O 통신 예외 발생: " + e.getMessage());
        } finally {
            // [Resource Clean-up] 어떤 상황에서든 최종적으로 소켓 커넥션이 완전하게 닫히도록 close 절차 보장
            try { 
                socket.close(); 
                System.out.println("[SERVER Log] 클라이언트 소켓 세션 정상 닫힘.");
            } catch (IOException e) {
                System.err.println("[SOCKET CLOSE ERROR] 소켓 해제 실패: " + e.getMessage());
            } 
        }
    }
}