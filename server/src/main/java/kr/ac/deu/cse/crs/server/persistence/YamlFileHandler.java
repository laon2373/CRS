package kr.ac.deu.cse.crs.server.persistence;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

/**
 * 데이터를 파일에 쓰고 읽는 기능을 지원
 * YAML 형식으로 데이터를 저장하고 불러온다.
 *
 * 주요 기능
 * save: 파라미터로 전달받은 인스턴스를 yaml파일로 저장
 * load: 파일에 저장된 데이터를 읽어와서 복원
 */
public class YamlFileHandler<T> implements DataRepository<T> {
    private final ObjectMapper mapper; // Jackson 라이브러리의 엔진. Java 인스턴스와 YAML 간의 변환 담당
    private final Class<T> type; // 런타임에 클래스 정보를 유지하는 필드
    private final Path filePath; // 파일 시스템 경로

    /**
     * @param type 저장/로드할 객체의 클래스 타입 (역직렬화 시 필요)
     * @param fileName 저장할 파일 이름 (확장자 제외)
     */
    public YamlFileHandler(Class<T> type, String fileName) {
        this.mapper = new ObjectMapper(new YAMLFactory()); // JSON이 아닌 YAML 문법을 사용하도록 설정
        this.mapper.registerModule(new JavaTimeModule()); // 날짜/시간 타입을 YAML에 맞게 변환하는 모듈
        this.mapper.registerModule(new ParameterNamesModule()); // 도메인 객체의 final 키워드와 풀 생성자를 그대로 사용
        this.type = type;
        // data.dir이라는 설정값이 없는 경우 기본값인 data 사용. 테스트를 위해 설정
        String baseDir = System.getProperty("data.dir", "data");
        this.filePath = Path.of(baseDir, fileName + ".yaml"); // 파일 경로 고정 (data 폴더 아래에 생성)
        initDirectory(); // 디렉토리 존재 여부 확인 후 생성
    }

    /** 디렉토리가 존재하지 않는 경우 자동으로 생성하는 메서드 */
    private void initDirectory() {
        File directory = filePath.getParent().toFile();
        if(!directory.exists()) {
            try {
                directory.mkdirs(); // 디렉토리 생성(상위 디렉토리까지 한 번에 생성함)
            } catch (Exception e) {
                if (!directory.mkdirs()) {
                    throw new RuntimeException("디렉토리 생성 실패");
                }
            }
        }
    }

    /** 객체를 YAML 파일로 직렬화하여 저장 */
    @Override
    public void save(T data) {
        // 동일한 디렉토리에 임시 파일 경로 생성
        Path tempPath = filePath.resolveSibling(filePath.getFileName().toString() + ".temp");

        try {
            // 임시 파일에 데이터 쓰기
            mapper.writeValue(tempPath.toFile(), data);

            // 임시 파일을 원본 경로로 이동 (기존 파일이 있으면 덮어씀)
            Files.move(tempPath, filePath,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            // 실패 시 생성된 임시 파일이 있다면 삭제
            try {
                Files.deleteIfExists(tempPath);
            } catch (IOException ignored) {}
            throw new RuntimeException("Failed to save file: " + filePath, e);
        }
    }

    /**
     * 파일에서 데이터를 불러와 객체로 복원
     */
    @Override
    public T load() {
        // findSafe()를 호출 후 결과가 없으면 예외를 던져 데이터의 존재를 보장
        return findSafe().orElseThrow(() -> new RuntimeException("Data not found at: " + filePath));
    }

    /**
     * 파일 존재 여부 체크 후 데이터를 안전하게 로드
     * @return 데이터가 있으면 Optional에 담아 반환, 없으면 빈 Optional 반환
     */
    public Optional<T> findSafe() {
        File file = filePath.toFile();

        // 파일이 없는데 읽으려고 하는 경우를 안전하게 처리 (빈 Optional 반환)
        if(!file.exists()) return Optional.empty();

        try {
            // YAML 텍스트 분석 후 type 클래스의 인스턴스 생성
            return Optional.ofNullable(mapper.readValue(file, type));
        } catch (IOException e) {
            // 추후 시간 남으면 로그 남기기
            return Optional.empty(); // 파싱 실패나 파일 읽기 오류 시 빈 값을 반환
        }
    }
}
