package kr.ac.deu.cse.crs.server.core.domain;

import java.time.LocalDateTime;

import static kr.ac.deu.cse.crs.common.constants.ErrorMessage.*;

public class Reservation {
    private final String reservationId;    // 예약 고유 ID
    private final String classroomId;      // 대상 강의실 ID
    private final String applicantId;      // 신청자 ID (학번/교번)
    private final Role applicantRole;      // 예약자 신분
    private final String date;             // 예약 날짜
    private final String timeSlot;         // 예약 시간
    private final String purpose;          // 사용 목적 
    private final int attendeeCount;       // 참석 인원 
    
    private final LocalDateTime createdAt; // 생성일시
    private Status status;                 // 상태: PENDING(대기), APPROVED(승인), REJECTED(거부)

    public Reservation(String reservationId, String classroomId, String applicantId,
                       Role applicantRole, String date, String timeSlot, 
                       String purpose, int attendeeCount, Status status) {
        if(reservationId == null || reservationId.isBlank()) {
            throw new IllegalArgumentException(RESERVATION_ID_INVALID);
        }
        if(classroomId == null || classroomId.isBlank()) {
            throw new IllegalArgumentException(CLASSROOM_ID_INVALID);
        }
        if(applicantId == null || applicantId.isBlank()) {
            throw new IllegalArgumentException(APPLICANT_ID_INVALID);
        }
        if(applicantRole == null) {
            throw new IllegalArgumentException("예약자의 권한 정보는 필수입니다.");
        }
        if(date == null || date.isBlank()) {
            throw new IllegalArgumentException(DATE_INVALID);
        }
        if(timeSlot == null || timeSlot.isBlank()) {
            throw new IllegalArgumentException(TIME_SLOT_INVALID);
        }
        
        // 목적과 인원수 필수 입력 검증
        if(purpose == null || purpose.isBlank()) {
            throw new IllegalArgumentException("사용 목적을 등록해야 합니다.");
        }
        if(attendeeCount <= 0) {
            throw new IllegalArgumentException("참석 인원을 1명 이상 등록해야 합니다.");
        }
        
        if(status == null) {
            throw new IllegalArgumentException(STATUS_INVALID);
        }

        this.reservationId = reservationId;
        this.classroomId = classroomId;
        this.applicantId = applicantId;
        this.applicantRole = applicantRole;
        this.date = date;
        this.timeSlot = timeSlot;
        
        // 필드 초기화
        this.purpose = purpose;
        this.attendeeCount = attendeeCount;
        
        this.createdAt = LocalDateTime.now();
        this.status = status;
    }

    public void approve() {
        if(this.status != Status.PENDING) {
            throw new IllegalStateException(APPROVE_PENDING_ONLY);
        }
        this.status = Status.APPROVED;
    }

    public void reject() {
        if(this.status == Status. REJECTED) {
            throw new IllegalStateException(INVALID_STATUS_FOR_REJECT);
        }
        this.status = Status.REJECTED;
    }

    // Getter
    public Status getStatus() { return status; }
    public String getTimeSlot() { return timeSlot; }
    public String getDate() { return date; }
    public String getApplicantId() { return applicantId; }
    public String getClassroomId() { return classroomId; }
    public String getReservationId() { return reservationId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Role getApplicantRole() { return applicantRole; }
    public String getPurpose() { return purpose; }
    public int getAttendeeCount() { return attendeeCount; }
}