package kr.ac.deu.cse.crs.server.persistence;

import kr.ac.deu.cse.crs.server.core.domain.Reservation;
import kr.ac.deu.cse.crs.server.core.domain.Role;
import kr.ac.deu.cse.crs.server.core.domain.Status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

class BackupRecoveryIntegrationTest {

    private YamlReservationRepository repository;
    private Reservation testRes;

    @BeforeEach
    void setUp() {
        // 실제 파일 입출력을 담당하는 진짜 Repository 인스턴스화 (loadInitialData 실행됨)
        repository = new YamlReservationRepository();
        
        // 백업/복구 테스트용 가짜 데이터 생성
        testRes = new Reservation("RES-BACKUP-999", "ROOM-101", "20223112", Role.STUDENT, "2026-12-31", "10:00-12:00", "시스템백업테스트", 5, Status.APPROVED);
    }

    @AfterEach
    void tearDown() {
        // 테스트 종료 후 실제 YAML 파일에 남은 쓰레기 데이터 정리 (flushToDisk 발생)
        repository.deleteById(testRes.getReservationId());
    }

    @Test
    @DisplayName("통합: 데이터 저장 시 YAML 파일 백업 및 시스템 재시작 시 복구(Load) 검증")
    void 백업_및_복구_통합_테스트() {
        // 1. 백업(Backup) 테스트
        // When 1: 데이터 저장 (내부적으로 flushToDisk() 호출되어 YAML 파일에 직렬화/백업됨)
        repository.save(testRes);

        // Then 1: 현재 메모리 캐시에 정상적으로 저장되었는지 1차 확인
        assertTrue(repository.findById(testRes.getReservationId()).isPresent(), "메모리 캐시에 데이터가 존재해야 함");

        // 2. 복구(Recovery) 테스트
        // When 2: 시스템(서버) 재시작을 시뮬레이션하기 위해 Repository 인스턴스를 아예 새로 생성
        // (이때 생성자에서 loadInitialData()가 호출되며 YAML 파일로부터 역직렬화 수행)
        YamlReservationRepository newRepositoryInstance = new YamlReservationRepository();

        // Then 2: 새로운 인스턴스의 메모리에 파일로부터 복구된 데이터가 존재하는지 통합 검증
        assertTrue(newRepositoryInstance.findById(testRes.getReservationId()).isPresent(), "YAML 파일로부터 데이터가 정상적으로 복구(Load)되어야 함");
        
        // 필드값이 깨지지 않고 완벽하게 역직렬화 되었는지 무결성 검사
        assertEquals("시스템백업테스트", newRepositoryInstance.findById(testRes.getReservationId()).get().getPurpose());
    }
}