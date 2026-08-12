package kr.ac.deu.cse.crs.server.persistence;

import kr.ac.deu.cse.crs.server.core.domain.Reservation;
import kr.ac.deu.cse.crs.server.core.domain.Role;
import kr.ac.deu.cse.crs.server.core.domain.Status;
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

public class YamlReservationRepositoryTest {

    private YamlReservationRepository repository;
    private final String RESERVATIONS_YAML_PATH = "test_data/reservations.yaml";

    @org.junit.jupiter.api.BeforeAll
    static void setTestEnvironment() {
        System.setProperty("data.dir", "test_data"); // 가짜 폴더로 경로 우회
    }

    @BeforeEach
    void setUp() throws IOException {
        // 기존에 남아 있을 수도 있는 가짜 파일 삭제
        Files.deleteIfExists(Path.of(RESERVATIONS_YAML_PATH));

        // 레포지토리 초기화
        repository = new YamlReservationRepository();
    }

    @AfterEach
    void tearDown() throws IOException {
        // 테스트 종료 후 파일 삭제
        Files.deleteIfExists(Path.of(RESERVATIONS_YAML_PATH));
    }

    @Test
    @DisplayName("예약 저장 및 공백(Trim) 무시 ID 조회 테스트")
    void saveAndFindByIdTrimTest() {
        // 테스트용 새로운 예약 생성
        Reservation newRes = new Reservation("RES-001", "공학관101", "20223100", Role.STUDENT, "2026-06-10", "10:00-12:00", "스터디", 5, Status.PENDING);
        repository.save(newRes);

        // 공백을 포함한 문자열로 검색 테스트
        Optional<Reservation> foundRes = repository.findById("   RES-001   ");

        assertTrue(foundRes.isPresent(), "공백이 포함된 ID로도 예약을 찾을 수 있어야 합니다.");
        assertEquals("공학관101", foundRes.get().getClassroomId());

        // 실제 디스크에 파일이 써졌는지 물리적 검증
        File file = new File(RESERVATIONS_YAML_PATH);
        assertTrue(file.exists(), "save 호출 시 하드디스크에 YAML 파일이 생성되어야 합니다.");
    }

    @Test
    @DisplayName("상태별 예약 목록 필터링(findByStatus) 테스트")
    void findByStatusTest() {
        // PENDING 2개, APPROVED 1개 저장
        repository.save(new Reservation("R1", "101", "A", Role.STUDENT, "2026-06-10", "10:00-11:00", "회의", 5, Status.PENDING));
        repository.save(new Reservation("R2", "102", "B", Role.STUDENT, "2026-06-11", "11:00-12:00", "스터디", 5, Status.PENDING));
        repository.save(new Reservation("R3", "103", "C", Role.PROFESSOR, "2026-06-12", "13:00-14:00", "정규강의", 5, Status.APPROVED));

        List<Reservation> pendingList = repository.findByStatus(Status.PENDING);
        List<Reservation> approvedList = repository.findByStatus(Status.APPROVED);

        assertEquals(2, pendingList.size(), "대기 중인 예약은 2개여야 합니다.");
        assertEquals(1, approvedList.size(), "승인된 예약은 1개여야 합니다.");
    }

    @Test
    @DisplayName("예약 삭제(deleteById) 시 캐시와 디스크 동기화 테스트")
    void deleteByIdTest() {
        // 데이터 하나 저장
        Reservation res = new Reservation("DEL-001", "101", "A", Role.STUDENT, "2026-06-10", "10:00-11:00", "테스트", 5, Status.PENDING);
        repository.save(res);

        // 공백을 포함하여 삭제 요청
        boolean isDeleted = repository.deleteById("  DEL-001  ");

        // 삭제 성공 여부 및 메모리에서 사라졌는지 확인
        assertTrue(isDeleted, "삭제가 성공적으로 수행되어야 합니다.");
        assertTrue(repository.findById("DEL-001").isEmpty(), "메모리 캐시에서 예약이 삭제되어야 합니다.");

        // 디스크 검증 (삭제 후 다시 레포지토리를 로드)
        YamlReservationRepository newRepoToVerifyDisk = new YamlReservationRepository();
        assertTrue(newRepoToVerifyDisk.findById("DEL-001").isEmpty(), "디스크 파일(reservations.yaml)에서도 완전히 지워져야 합니다.");
    }
}