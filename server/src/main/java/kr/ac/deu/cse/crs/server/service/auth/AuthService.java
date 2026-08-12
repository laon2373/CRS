package kr.ac.deu.cse.crs.server.service.auth;

import kr.ac.deu.cse.crs.server.core.domain.SchoolMember;
import kr.ac.deu.cse.crs.server.core.domain.User;
import kr.ac.deu.cse.crs.server.core.repository.AuthRepository;
import kr.ac.deu.cse.crs.server.core.repository.SchoolMemberRepository;
import kr.ac.deu.cse.crs.server.util.SecurityUtil;

public class AuthService {
    private final AuthRepository authRepository;
    private final SchoolMemberRepository schoolMemberRepository;
    private final SignUpValidator signUpValidator;

    public AuthService(AuthRepository authRepository,
                       SchoolMemberRepository schoolMemberRepository) {
        this.authRepository = authRepository;
        this.schoolMemberRepository = schoolMemberRepository;
        signUpValidator = new SignUpValidator(authRepository);
    }

    // ----------회원가입----------
    public String signUp(String id, String password, String name) {
        String err;

        // 입력값 형식 확인 및 중복 가입 방지
        if ((err = signUpValidator.checkId(id)) != null) return err;
        if ((err = signUpValidator.checkPassword(password)) != null) return err;
        if ((err = signUpValidator.checkName(name)) != null) return err;

        // 학사 명부 대조
        SchoolMember masterRecord = schoolMemberRepository.findById(id).orElse(null);

        if(masterRecord == null) {
            return RegistrationError.NOT_A_SCHOOL_MEMBER;
        }

        // 도용 방지
        if (!masterRecord.getName().equals(name)) {
            return RegistrationError.NAME_MISMATCH;
        }

        String encryptedPassword = SecurityUtil.encrypt(password);

        User newUser = new User(id, encryptedPassword, name, masterRecord.getRole());

        synchronized(this) {
            if ((err = signUpValidator.checkId(id)) != null) return err;
            authRepository.create(newUser);
        }

        // 성공
        return null;
    }

    public User login(String id, String password) {
        User user = authRepository.findById(id);
        if(user == null) {
            return null;
        }

        if(SecurityUtil.matches(password, user.getPassword())) {
            // 로그인 성공, 정보 반환
            return user;
        }
        // 비밀번호 틀림
        return null;
    }
}