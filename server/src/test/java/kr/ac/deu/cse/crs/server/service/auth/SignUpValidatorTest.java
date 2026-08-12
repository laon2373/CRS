package kr.ac.deu.cse.crs.server.service.auth;

import kr.ac.deu.cse.crs.server.core.repository.AuthRepository;
import kr.ac.deu.cse.crs.server.core.domain.User;
import kr.ac.deu.cse.crs.server.core.domain.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SignUpValidatorTest {

    private AuthRepository authRepositoryMock;
    private SignUpValidator validator;

    @BeforeEach
    void setUp() {
        // Given: 테스트 시작 전, 매번 가짜 DB(Mock)를 만들고 Validator에 주입
        authRepositoryMock = mock(AuthRepository.class);
        validator = new SignUpValidator(authRepositoryMock);
    }

    @Test
    void 이미_가입된_아이디면_ID_ALREADY_EXISTS_반환() {
        // Given: 가짜 DB에 "20223112" 학번이 이미 있다고 침
        User dummyUser = new User("20223112", "pw", "김현준", Role.STUDENT);
        when(authRepositoryMock.findById("20223112")).thenReturn(dummyUser);

        // When: 이 학번으로 검증을 시도하면
        String result = validator.checkId("20223112");

        // Then: 이미 존재하는 아이디 에러가 튀어나와야 함
        assertEquals(RegistrationError.ID_ALREADY_EXISTS, result);
    }

    @Test
    void 비밀번호_규칙에_안맞으면_INVALID_PASSWORD_FORMAT_반환() {
        // Given: 특수문자가 빠진 잘못된 비밀번호
        String wrongPassword = "password1234";

        // When: 검증을 시도하면
        String result = validator.checkPassword(wrongPassword);

        // Then: 포맷 에러가 발생해야 함
        assertEquals(RegistrationError.INVALID_PASSWORD_FORMAT, result);
    }

    @Test
    void 정상적인_입력이면_에러없이_null_반환() {
        // Given: DB에 없는 학번, 완벽한 비번, 완벽한 이름
        when(authRepositoryMock.findById("20223000")).thenReturn(null);

        // When: 모두 검사
        String idResult = validator.checkId("20223000");
        String pwResult = validator.checkPassword("Valid!1234");
        String nameResult = validator.checkName("홍길동");

        // Then: 전부 문제없음(null)이어야 함
        assertNull(idResult);
        assertNull(pwResult);
        assertNull(nameResult);
    }
}