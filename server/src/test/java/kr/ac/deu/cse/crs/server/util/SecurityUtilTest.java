package kr.ac.deu.cse.crs.server.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SecurityUtilTest {

    @Test
    void 암호화_및_검증_테스트() {
        String rawPassword = "password123!";
        
        // 1. 암호화 진행 (SecurityUtil에 있는 메소드 호출)
        String encrypted = SecurityUtil.encrypt(rawPassword);
        
        // 2. 검증 1: 암호화된 값은 평문(rawPassword)이랑 같으면 안 됨
        assertNotEquals(rawPassword, encrypted);
        
        // 3. 검증 2: 암호화된 값을 가지고 matches를 돌리면 true가 나와야 함
        assertTrue(SecurityUtil.matches(rawPassword, encrypted));
        
        // 4. 검증 3: 틀린 비밀번호로 matches를 돌리면 false가 나와야 함
        assertFalse(SecurityUtil.matches("wrongPassword", encrypted));
    }
}