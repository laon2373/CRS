package kr.ac.deu.cse.crs.server.service.auth;

import kr.ac.deu.cse.crs.server.core.repository.AuthRepository;
import kr.ac.deu.cse.crs.server.core.repository.SchoolMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.Optional;

class AuthServiceTest {
    private AuthRepository authRepo;
    private SchoolMemberRepository schoolRepo;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        authRepo = mock(AuthRepository.class);
        schoolRepo = mock(SchoolMemberRepository.class);
        authService = new AuthService(authRepo, schoolRepo);
    }

    @Test
    void 회원가입_시_학사명부에_없으면_에러() {
        // 학사 명부(SchoolRepo)에 데이터가 없다고 가정(Mocking)
        when(schoolRepo.findById("9999")).thenReturn(Optional.empty());
        
        String result = authService.signUp("9999", "Pass123!", "홍길동");
        
        // 결과가 NOT_A_SCHOOL_MEMBER 에러인지 확인
        assertEquals(RegistrationError.NOT_A_SCHOOL_MEMBER, result);
    }
}