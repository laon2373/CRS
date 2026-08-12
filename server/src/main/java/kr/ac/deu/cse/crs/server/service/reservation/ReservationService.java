package kr.ac.deu.cse.crs.server.service.reservation;

import kr.ac.deu.cse.crs.server.core.domain.*;
import kr.ac.deu.cse.crs.server.core.repository.ClassroomRepository;
import kr.ac.deu.cse.crs.server.core.repository.ReservationRepository;
import kr.ac.deu.cse.crs.server.service.notification.NotificationService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static kr.ac.deu.cse.crs.common.constants.ErrorMessage.NOT_EXIST_RESERVATION_ID;

public class ReservationService {
    private final ReservationRepository reservationRepository;
    private final ClassroomRepository classroomRepository;
    private final NotificationService notificationService;

    // 실시간 푸시 알림 보관함
    private final Map<String, List<String>> alertBox = new ConcurrentHashMap<>();

    // 강의실별 정규 강의 및 학사 일정 차단 스케줄 보관함 (메모리 구조 체계화)
    // 데이터 저장 형태: "YYYY-MM-DD,HH:mm-HH:mm"
    private final Map<String, List<String>> regularLectures = new ConcurrentHashMap<>();

    public ReservationService(ReservationRepository reservationRepository,
                              ClassroomRepository classroomRepository,
                              NotificationService notificationService) {
        this.reservationRepository = reservationRepository;
        this.classroomRepository = classroomRepository;
        this.notificationService = notificationService;
    }

    public void addAlert(String userId, String message) {
        alertBox.computeIfAbsent(userId, k -> new ArrayList<>()).add(message);
    }

    public List<String> getAndClearAlerts(String userId) {
        List<String> alerts = alertBox.remove(userId);
        return alerts != null ? alerts : new ArrayList<>();
    }

    public synchronized void makeReservation(String classroomId, String applicantId, Role role, 
                                             String date, String timeSlot, String purpose, int attendeeCount) throws Exception {

        Classroom classroom = classroomRepository.findById(classroomId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 강의실 ID입니다."));

        String[] times = timeSlot.split("-");
        if (times.length != 2) throw new IllegalArgumentException("올바르지 않은 시간 형식입니다.");

        LocalDate resDate = LocalDate.parse(date);
        LocalTime startTime = LocalTime.parse(times[0].trim());
        LocalTime endTime = LocalTime.parse(times[1].trim());

        long minutes = Duration.between(startTime, endTime).toMinutes();

        // 당일 예약 금지 (학생)
        if(role == Role.STUDENT) {
            if (!resDate.isAfter(LocalDate.now())) {
                throw new IllegalArgumentException("강의실 사전 예약은 당일 23:59 전까지만 접수 가능합니다. (당일 예약 불가)");
            }
        }

        // 수용 인원은 DB값의 50%로 제한 (학생)
        if(role == Role.STUDENT) {
            int maxAllowedCount = (int) (classroom.getMaxCapacity() * 0.5);
            if (attendeeCount > maxAllowedCount) {
                throw new IllegalArgumentException("이 강의실의 실제 수용 가능 인원은 " + maxAllowedCount + "명입니다.");
            }
        }

        if (role == Role.STUDENT) {
            if (minutes > 120) throw new IllegalArgumentException("학생 예약 가능 시간은 최대 2시간입니다.");
        } 
        else if (role == Role.PROFESSOR) {
            if (minutes > 180) throw new IllegalArgumentException("교수 예약 가능 시간은 최대 3시간입니다.");
        }

        // 조교가 날짜별로 사전에 차단 등록해 둔 학사 스케줄과 겹치는지 엄격하게 검증
        String blockedPeriods = getBlockedPeriodsForDate(classroomId, date);
        if (!blockedPeriods.isEmpty()) {
            for (String slot : blockedPeriods.split(";")) {
                String[] bTimes = slot.split("-");
                if (bTimes.length == 2) {
                    LocalTime bStart = LocalTime.parse(bTimes[0].trim());
                    LocalTime bEnd = LocalTime.parse(bTimes[1].trim());
                    // 표준 겹침 조건 충족 시 예외 발산
                    if (startTime.isBefore(bEnd) && bStart.isBefore(endTime)) {
                        throw new IllegalArgumentException("선택하신 시간대에 행정 등록된 정규 강의 또는 학사 일정[" + slot + "]이 선점되어 있어 예약이 불가능합니다.");
                    }
                }
            }
        }

        String reservationId;
        while (true) {
            reservationId = "RES-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            if (reservationRepository.findById(reservationId).isEmpty()) break;
        }

        if (role == Role.PROFESSOR) {
            processProfessorConflict(classroomId, date, startTime, endTime);
            Reservation newRes = new Reservation(reservationId, classroomId, applicantId, role, date, timeSlot, purpose, attendeeCount, Status.APPROVED);
            reservationRepository.save(newRes);
        }
        else if (role == Role.STUDENT) {
            Reservation newRes = new Reservation(reservationId, classroomId, applicantId, role, date, timeSlot, purpose, attendeeCount, Status.PENDING);
            reservationRepository.save(newRes);
        }
    }

    private void processProfessorConflict(String classroomId, String date, LocalTime pStart, LocalTime pEnd) throws Exception {
        List<Reservation> allRes = reservationRepository.findAll();
        for (Reservation existing : allRes) {
            if (!existing.getClassroomId().equals(classroomId) || !existing.getDate().equals(date)) continue;
            if (existing.getStatus() == Status.REJECTED) continue; 

            String[] eTimes = existing.getTimeSlot().split("-");
            LocalTime eStart = LocalTime.parse(eTimes[0].trim());
            LocalTime eEnd = LocalTime.parse(eTimes[1].trim());

            if (eStart.isBefore(pEnd) && pStart.isBefore(eEnd)) {
                if (existing.getApplicantRole() == Role.STUDENT) {
                    existing.reject(); 
                    reservationRepository.save(existing);
                    
                    String msg = "⚠️ [예약 강제 취소 안내]\n예약하신 '" + date + " " + existing.getTimeSlot() + 
                                 "' 시간에 교수님의 우선 배정이 발생하여 기존 예약이 시스템에 의해 취소되었습니다.";
                    addAlert(existing.getApplicantId(), msg);

                } else if (existing.getApplicantRole() == Role.PROFESSOR && existing.getStatus() == Status.APPROVED) {
                    throw new Exception("이미 다른 교수님의 확정된 예약(" + existing.getTimeSlot() + ")과 시간이 중복됩니다.");
                }
            }
        }
    }

    public List<Reservation> getPendingReservations() { return reservationRepository.findByStatus(Status.PENDING); }

    // 예약 승인 처리 (공백 완벽 제거 적용)
    public void approve(String reservationId) {
        String cleanId = reservationId != null ? reservationId.trim() : "";
        Reservation target = reservationRepository.findById(cleanId)
                .orElseThrow(() -> new IllegalArgumentException(NOT_EXIST_RESERVATION_ID + " (요청된 ID: [" + cleanId + "])"));
        target.approve(); 
        reservationRepository.save(target);
    }

    // 예약 거절 처리 (공백 완벽 제거 적용)
    public void reject(String reservationId) {
        String cleanId = reservationId != null ? reservationId.trim() : "";
        Reservation target = reservationRepository.findById(cleanId)
                .orElseThrow(() -> new IllegalArgumentException(NOT_EXIST_RESERVATION_ID + " (요청된 ID: [" + cleanId + "])"));
        target.reject(); 
        reservationRepository.save(target);
    }

    public String getFilterMetadata() {
        List<Classroom> allClassrooms = classroomRepository.findAll();
        java.util.Set<String> buildings = allClassrooms.stream().map(Classroom::getBuilding).collect(Collectors.toSet());
        java.util.Set<String> equipments = allClassrooms.stream().flatMap(c -> c.getEquipments().stream()).map(Equipment::getName).collect(Collectors.toSet());
        return "BUILDINGS:" + String.join(",", buildings) + "|EQUIPMENTS:" + String.join(",", equipments);
    }

    public List<Reservation> getReservations(String classroomId, String filterType, String dateTarget, String sortType) {
        List<Reservation> allReservations = reservationRepository.findAll();
        List<Reservation> filtered = filterReservations(allReservations, classroomId, filterType, dateTarget);
        return sortReservations(filtered, sortType);
    }

    private List<Reservation> filterReservations(List<Reservation> list, String classroomId, String filterType, String dateTarget) {
        return list.stream()
                .filter(r -> classroomId.equals("ALL") || r.getClassroomId().equals(classroomId))
                .filter(r -> {
                    if ("DAILY".equals(filterType)) return r.getDate().equals(dateTarget);
                    if ("MONTHLY".equals(filterType)) return r.getDate().startsWith(dateTarget);
                    if ("WEEKLY".equals(filterType)) {
                        java.time.LocalDate target = java.time.LocalDate.parse(dateTarget);
                        java.time.LocalDate res = java.time.LocalDate.parse(r.getDate());
                        int targetWeek = target.get(java.time.temporal.WeekFields.ISO.weekOfWeekBasedYear());
                        int resWeek = res.get(java.time.temporal.WeekFields.ISO.weekOfWeekBasedYear());
                        return (target.getYear() == res.getYear()) && (targetWeek == resWeek);
                    }
                    return true;
                }).collect(Collectors.toList());
    }

    private List<Reservation> sortReservations(List<Reservation> list, String sortType) {
        return list.stream().sorted((r1, r2) -> {
            if ("CREATED".equals(sortType)) return r1.getCreatedAt().compareTo(r2.getCreatedAt());
            int dateCompare = r1.getDate().compareTo(r2.getDate());
            return (dateCompare != 0) ? dateCompare : r1.getTimeSlot().compareTo(r2.getTimeSlot());
        }).collect(Collectors.toList());
    }

    public List<Classroom> searchClassrooms(String building, List<String> equipmentNames) {
        return classroomRepository.searchClassrooms(building, equipmentNames);
    }

    public void cancelReservation(String payload) throws Exception {
        boolean success = reservationRepository.deleteById(payload.trim());
        if (!success) throw new Exception("해당 예약을 찾을 수 없거나 이미 삭제되었습니다.");
    }

    // 수신되는 데이터 규격 포맷 가이드: "강의실ID,YYYY-MM-DD,시간대"
    public void addRegularLecture(String payload) {
        if (payload == null || payload.isBlank()) return;
        String[] tokens = payload.split(",");
        if (tokens.length < 3) throw new IllegalArgumentException("정규강의 정보 규격 오류 (올바른 규격: 강의실ID,YYYY-MM-DD,시간대)");
        
        String classroomId = tokens[0].trim();
        String date = tokens[1].trim();
        String timeSlot = tokens[2].trim();
        
        List<String> list = regularLectures.computeIfAbsent(classroomId, k -> new ArrayList<>());
        String entry = date + "," + timeSlot;
        if (!list.contains(entry)) {
            list.add(entry);
        }
    }

    // 전체 캐시 내역 추출용 메서드
    public String getLecturePeriods(String payload) {
        if (payload == null || payload.isBlank()) return "";
        String classroomId = payload.split(",")[0].trim();
        
        List<String> lectures = regularLectures.get(classroomId);
        if (lectures == null || lectures.isEmpty()) return "";
        return String.join(";", lectures);
    }

    // 특정 강의실과 지정된 날짜에 매칭되는 시간 차단선 정보만 필터해내는 유틸리티 메서드
    public String getBlockedPeriodsForDate(String classroomId, String date) {
        List<String> lectures = regularLectures.get(classroomId);
        if (lectures == null || lectures.isEmpty()) return "";
        
        return lectures.stream()
                .filter(l -> l.startsWith(date + ","))
                .map(l -> l.substring(date.length() + 1)) // 날짜 헤더 정보를 떼어내고 "시간대" 문자열만 남김
                .collect(Collectors.joining(";"));
    }

    // 이미 승인(APPROVED) 상태로 완전히 굳어진 예약 건이더라도 조교가 원하면 언제든 사유를 동반하여 REJECTED 상태로 강제 덮어쓰기 허용
    public void rejectWithReason(String reservationId, String reason) {
        String cleanId = reservationId != null ? reservationId.trim() : "";
        Reservation target = reservationRepository.findById(cleanId)
                .orElseThrow(() -> new IllegalArgumentException(NOT_EXIST_RESERVATION_ID + " (요청된 ID: [" + cleanId + "])"));
        
        // 상태값의 검증 과정 없이 강제로 무조건 거절 상태 전환 유도
        target.reject(); 
        reservationRepository.save(target);
        
        // 실시간 타이머 팝업 패킷 연계 시스템 메시지 적재
        String msg = "[예약 반려 안내]\n예약하신 '" + target.getDate() + " " + target.getTimeSlot() +
                     "' 건이 조교에 의해 최종 반려되었습니다.\n사유: " + reason;
        addAlert(target.getApplicantId(), msg);
    }
}