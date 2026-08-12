package kr.ac.deu.cse.crs.common.constants;

/**
 * 시스템 전체에서 사용하는 에러 메시지 상수 정의
 */
public class ErrorMessage {
    // 인스턴스 생성 방지
    private ErrorMessage() {}

    // 유저 관련 에러
    public static final String USER_ID_REQUIRED = "사용자 ID는 필수입니다.";
    public static final String PASSWORD_REQUIRED = "비밀번호는 필수입니다.";
    public static final String NAME_REQUIRED = "이름은 필수입니다.";
    public static final String ROLE_REQUIRED = "권한은 필수입니다.";

    // 강의실 관련 에러
    public static final String BUILDING_REQUIRED = "건물명은 필수입니다.";
    public static final String ROOM_NUMBER_REQUIRED = "호수는 필수입니다.";
    public static final String CAPACITY_INVALID = "정원은 0보다 커야 합니다.";
    public static final String EQUIPMENT_NAME_REQUIRED = "기자재 이름은 필수입니다.";
    public static final String EQUIPMENT_QUANTITY_INVALID = "기자재 수량은 최소 1개 이상이어야 합니다.";

    // 예약 생성 관련 에러
    public static final String RESERVATION_ID_INVALID = "RESERVATION_ID: 유효하지 않은 값입니다.";
    public static final String CLASSROOM_ID_INVALID = "CLASSROOM_ID: 유효하지 않은 값입니다.";
    public static final String APPLICANT_ID_INVALID = "APPLICANT_ID: 유효하지 않은 값입니다.";
    public static final String DATE_INVALID = "DATE: 유효하지 않은 값입니다.";
    public static final String TIME_SLOT_INVALID = "TIME_SLOT: 유효하지 않은 값입니다.";
    public static final String STATUS_INVALID = "STATUS: 유효하지 않은 값입니다.";
    public static final String APPROVE_PENDING_ONLY = "대기 중인 예약만 승인할 수 있습니다.";
    public static final String INVALID_STATUS_FOR_REJECT = "대기 중 혹은 완료된 예약만 거부할 수 있습니다.";

    // ReservationService 관련
    public static final String NOT_EXIST_RESERVATION_ID = "존재하지 않는 예약 ID입니다.";
}