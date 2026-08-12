package kr.ac.deu.cse.crs.server.persistence;

import kr.ac.deu.cse.crs.server.persistence.YamlFileHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * YamlFileHandler의 기능을 검증하기 위한 테스트 클래스
 *
 * 주요 테스트 항목:
 *     객체의 YAML 직렬화 및 파일 저장 여부
 *     저장된 YAML 파일의 객체 복원(역직렬화) 정확성
 *     파일 부재 시 Optional.empty() 반환 여부
 *
 * @author 임태종
 * @see YamlFileHandler
 */
public class YamlFileHandlerTest {
    /** 테스트용 임시 데이터 객체 */
    record TestData(String name, String role, int level) {}

    private static final String FILE_NAME = "test_data";

    @org.junit.jupiter.api.BeforeAll
    static void setTestEnvironment() {
        System.setProperty("data.dir", "test_data");
    }

    @AfterEach
    void cleanup() {
        Path filePath = Path.of("test_data", FILE_NAME + ".yaml");

        try {
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            fail("파일 삭제 중 오류 발생: " + e.getMessage());
        }
    }

    @Test
    @DisplayName("YAML 저장 및 로드 테스트")
    void saveAndLoadTest() {
        // 1. 데이터 준비
        YamlFileHandler<TestData> handler = new YamlFileHandler<>(TestData.class, FILE_NAME);
        TestData originalData = new TestData("임태종", "Student", 24);

        // 2. 실행
        handler.save(originalData);
        TestData loadedData = handler.load();

        // 3. 검증 (원본과 로드된 데이터 비교)
        assertNotNull(loadedData, "로드된 데이터는 null이 아니어야 함");
        assertEquals(originalData.name(), loadedData.name(), "name 데이터가 일치하지 않습니다.");
        assertEquals(originalData.role(), loadedData.role(), "role 데이터가 일치하지 않습니다.");
        assertEquals(originalData.level(), loadedData.level(), "level 데이터가 일치하지 않습니다.");
    }

    /*@Test
    @DisplayName("다양한 타입의 YAML 저장 테스트")
    void multiTypeSaveTest() {
        // 1. 데이터 준비
        Integer originalNum = 10;
        String originalStr = "testStr";
        double[] originalArr = new double[5];
        for (int i = 0; i < 5; i++) originalArr[i] = 1.0 + i;

        // 2. 각각 다른 파일 이름을 사용하여 핸들러 생성
        YamlFileHandler<Integer> handler1 = new YamlFileHandler<>(Integer.class, "num_data");
        YamlFileHandler<String> handler2 = new YamlFileHandler<>(String.class, "str_data");
        YamlFileHandler<double[]> handler3 = new YamlFileHandler<>(double[].class, "arr_data");

        // 3. 실행 및 검증
        assertDoesNotThrow(() -> {
            handler1.save(originalNum);
            handler2.save(originalStr);
            handler3.save(originalArr);
        });

        // 4. 로드 확인
        assertArrayEquals(originalArr, handler3.load(), "배열 데이터가 일치해야 합니다.");
    }*/
}