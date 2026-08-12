package kr.ac.deu.cse.crs.server.persistence;

import kr.ac.deu.cse.crs.server.core.domain.Role;
import kr.ac.deu.cse.crs.server.core.domain.SchoolMember;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class YamlSchoolMemberRepositoryTest {

    private YamlSchoolMemberRepository repository;
    private final String SCHOOL_MEMBER_YAML_PATH = "test_data/SchoolMember.yaml";

    @org.junit.jupiter.api.BeforeAll
    static void setTestEnvironment() {
        System.setProperty("data.dir", "test_data"); // 가짜 폴더로 경로 우회
    }

    @BeforeEach
    void setUp() throws IOException {
        // 테스트용 data 디렉토리 보장
        File dataDir = new File("data");
        if (!dataDir.exists()) dataDir.mkdirs();

        // 테스트 시작 전 찌꺼기 파일 삭제
        Files.deleteIfExists(Path.of(SCHOOL_MEMBER_YAML_PATH));

        // 빈 상태에서 레포지토리 초기화
        repository = new YamlSchoolMemberRepository();
    }

    @AfterEach
    void tearDown() throws IOException {
        // 테스트 종료 후 파일 삭제
        Files.deleteIfExists(Path.of(SCHOOL_MEMBER_YAML_PATH));
    }

    @Test
    @DisplayName("학교 구성원 데이터 저장 및 조회 테스트 (Enum 직렬화 검증)")
    void saveAndFindByIdTest() {
        // 학생 데이터 생성
        SchoolMember student = new SchoolMember("20223100", "임태종", "컴퓨터소프트웨어공학과", Role.STUDENT);
        repository.save(student);

        // 저장된 아이디로 조회
        Optional<SchoolMember> foundMember = repository.findById("20223100");

        // Enum 데이터까지 파일에 잘 적혔다가 복원되었는지 확인
        assertTrue(foundMember.isPresent(), "저장된 데이터를 찾을 수 있어야 합니다.");
        assertEquals("임태종", foundMember.get().getName());
        assertEquals(Role.STUDENT, foundMember.get().getRole(), "Enum 타입(Role)이 정확히 복원되어야 합니다.");

        // 파일 물리적 생성 검증
        File file = new File(SCHOOL_MEMBER_YAML_PATH);
        assertTrue(file.exists(), "하드디스크에 SchoolMember.yaml 파일이 생성되어야 합니다.");
    }

    @Test
    @DisplayName("직위(Role) 기반 구성원 목록 필터링 테스트")
    void findByRoleTest() {
        // 다양한 권한의 사용자 저장
        repository.save(new SchoolMember("20223101", "학생1", "컴퓨터소프트웨어공학과", Role.STUDENT));
        repository.save(new SchoolMember("20223102", "학생2", "컴퓨터소프트웨어공학과", Role.STUDENT));
        repository.save(new SchoolMember("50972", "교수1", "컴퓨터소프트웨어공학과", Role.PROFESSOR));
        repository.save(new SchoolMember("65802", "조교1", "컴퓨터소프트웨어공학과", Role.TA));

        // 권한별 조회
        List<SchoolMember> students = repository.findByRole(Role.STUDENT);
        List<SchoolMember> professors = repository.findByRole(Role.PROFESSOR);
        List<SchoolMember> assistants = repository.findByRole(Role.TA);

        // 개수 검증
        assertEquals(2, students.size(), "학생은 2명이어야 합니다.");
        assertEquals(1, professors.size(), "교수는 1명이어야 합니다.");
        assertEquals(1, assistants.size(), "조교는 1명이어야 합니다.");
    }
}