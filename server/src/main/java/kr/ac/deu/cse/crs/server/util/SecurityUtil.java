package kr.ac.deu.cse.crs.server.util;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public class SecurityUtil {

    private static final int SALT_SIZE = 16; // 16바이트 솔트

    private SecurityUtil() {}

    /**
     * 문자열을 함호화 하는 함수 (Salt 생성 + Hashing)
     * @return "Salt:Hash" 형태의 문자열
     */
    public static String encrypt(String plainData) {
        try {
            // 랜덤 솔트 생성
            SecureRandom random = new SecureRandom();
            byte[] salt = new byte[SALT_SIZE];
            random.nextBytes(salt);

            // 해싱 (SHA-256 + Salt)
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt); // 솔트 투입
            byte[] hash = md.digest(plainData.getBytes());

            // 저장용 문자열 생성
            // 포맷: "솔트:해시값"
            return Base64.getEncoder().encodeToString(salt) + ":" +
                    Base64.getEncoder().encodeToString(hash);

        } catch (Exception e) {
            throw new RuntimeException("암호화 실패", e);
        }
    }

    /**
     * [검증] 입력된 문자열이 기존 문자열과 같은지 확인
     */
    public static boolean matches(String inputData, String storedData) {
        try {
            // 저장된 값에서 Salt와 Hash 분리
            String[] parts = storedData.split(":");
            if (parts.length != 2) return false;

            byte[] salt = Base64.getDecoder().decode(parts[0]);
            String storedHash = parts[1];

            // 입력된 문자열을 같은 Salt로 해싱
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt); // 꺼낸 솔트 투입
            byte[] computedHashBytes = md.digest(inputData.getBytes());
            String computedHash = Base64.getEncoder().encodeToString(computedHashBytes);

            // 비교
            return storedHash.equals(computedHash);

        } catch (Exception e) {
            return false; // 파싱 에러 등 발생 시 불일치 처리
        }
    }
}