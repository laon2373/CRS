package kr.ac.deu.cse.crs.server.service.auth;

/**
 * 회원가입 시 발생할 수 있는 에러 코드
 */
public class RegistrationError {
    // ==========================================
    // [회원가입(인증) 관련 에러]
    // ==========================================
    
    // 아이디 관련 에러
    public static final String ID_ALREADY_EXISTS = "이미 사용 중인 아이디입니다.";
    public static final String ID_IS_EMPTY = "아이디를 입력해 주세요.";

    // 비밀번호 관련 에러
    public static final String INVALID_PASSWORD_LENGTH = "비밀번호는 8자 이상이어야 합니다.";
    public static final String INVALID_PASSWORD_FORMAT = "비밀번호는 영문, 숫자, 특수문자(!, @, #, $, %, ^, &, (, ), *)를 1개 이상 포함해야 합니다.";
    public static final String PASSWORD_MISMATCH = "비밀번호 확인이 일치하지 않습니다.";
    public static final String PASSWORD_IS_EMPTY = "비밀번호를 입력해 주세요.";
    public static final String CONFIRM_PASSWORD_IS_EMPTY = "비밀번호 확인란을 입력해 주세요.";

    // 개인정보 형식 에러
    public static final String INVALID_NAME_FORMAT = "이름에 특수문자나 숫자를 사용할 수 없습니다.";
    public static final String NAME_IS_EMPTY = "이름을 입력해 주세요.";

    // 학교 명부 대조 관련 오류
    public static final String NOT_A_SCHOOL_MEMBER = "등록되지 않은 학번입니다";
    public static final String NAME_MISMATCH = "학사 정보의 이름과 일치하지 않습니다.";

    // 서버 오류
    public static final String REGISTRATION_FAILED_UNKNOWN = "알 수 없는 오류로 회원가입에 실패했습니다.";
}
