package kr.ac.deu.cse.crs.server.service.auth;

import kr.ac.deu.cse.crs.server.core.repository.AuthRepository;
import kr.ac.deu.cse.crs.server.service.auth.RegistrationError;

public class SignUpValidator {
    private final AuthRepository authRepository;

    public SignUpValidator(AuthRepository authRepository) {
        this.authRepository = authRepository;
    }

    // ----------아이디 검사----------
    /**
     * 이미 가입된 유저인지 확인
     * 에러 발생 시 해당하는 에러 메시지 반환
     */
    public String checkId(String id) {
        // 아이디가 입력되지 않음
        if(id == null || id.isEmpty()) {
            return RegistrationError.ID_IS_EMPTY;
        }
        // 이미 등록된 아이디
        else if(authRepository.findById(id) != null) {
            return RegistrationError.ID_ALREADY_EXISTS;
        }
        // 문제 없음
        return null;
    }

    // ----------비밀번호 검사----------
    /**
     * 비밀번호의 유효성을 검사하는 메서드
     * 에러 발생 시 해당하는 에러 메시지 반환
     */
    public String checkPassword(String password) {
        // 비밀번호가 입력되지 않음
        if(password == null || password.isEmpty()) {
            return RegistrationError.PASSWORD_IS_EMPTY;
        }
        // 비밀번호의 길이가 8자 미만
        else if(password.length() < 8) {
            return RegistrationError.INVALID_PASSWORD_LENGTH;
        }
        // 비밀번호 형식이 올바르지 않음
        else if(!isValidPasswordFormat(password)) {
            return RegistrationError.INVALID_PASSWORD_FORMAT;
        }
        // 문제 없음
        return null;
    }

    /** 비밀번호 확인란 검사 메서드 */
    public String checkConfirmPassword(String password, String confirmPassword) {
        // 비밀번호가 입력되지 않음
        if(password == null || password.isEmpty()) {
            return RegistrationError.PASSWORD_IS_EMPTY;
        }
        // 비밀번호 확인란이 입력되지 않음
        else if(confirmPassword == null || confirmPassword.isEmpty()) {
            return RegistrationError.CONFIRM_PASSWORD_IS_EMPTY;
        }
        // 비밀번호와 비밀번호 확인 입력란의 데이터가 일치하지 않음
        else if(!password.equals(confirmPassword)) {
            return RegistrationError.PASSWORD_MISMATCH;
        }
        // 문제 없음
        return null;
    }

    /** 비밀번호 형식 검사 */
    private boolean isValidPasswordFormat(String password) {
        // 최소 1개의 영문을 포함하는지 검사
        boolean hasAlpha = password.matches(".*[a-zA-Z].*");
        // 최소 1개의 숫자를 포함하는지 검사
        boolean hasDigit = password.matches(".*[0-9].*");
        // 최소 1개의 특수문자를 포함하는지 검사
        boolean hasSpecial = password.matches(".*[!@#$%^&*()].*");
        // 허용되지 않는 문자가 포함되었는지 검사
        boolean hasInvalid = !password.matches("^[a-zA-Z0-9!@#$%^&*()]+$");

        // 조건 1, 2, 3을 만족하고 4는 아닌 경우가 true
        return hasAlpha && hasDigit && hasSpecial && !hasInvalid;
    }

    // ----------개인정보 검사----------
    /**
     * 이름의 유효성을 검사하는 메서드
     * 에러 발생 시 해당하는 에러 메시지 반환
     */
    public String checkName(String name) {
        // 이름이 입력되지 않음
        if(name == null || name.isEmpty()) {
            return RegistrationError.NAME_IS_EMPTY;
        }
        // 이름 형식이 잘못됨 (숫자, 특수문자 포함)
        else if(!isValidNameFormat(name)) {
            return RegistrationError.INVALID_NAME_FORMAT;
        }
        // 문제 없음
        return null;
    }

    /** 이름 형식 검사 */
    private boolean isValidNameFormat(String name) {
        // 숫자가 포함되었는지 확인
        boolean hasDigit = name.matches(".*[0-9].*");
        // 특수문자가 포함되었는지 확인
        boolean hasSpecial = name.matches(".*[\\p{Punct}].*");

        // 결과 반환
        return !hasDigit && !hasSpecial;
    }
}