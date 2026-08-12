package kr.ac.deu.cse.crs.server.persistence;

import kr.ac.deu.cse.crs.server.core.domain.Classroom;
import kr.ac.deu.cse.crs.server.core.domain.Equipment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

class SearchRoomTest {

    private YamlClassroomRepository repository;

    @BeforeEach
    void setUp() {
        // 실제 인스턴스를 생성하여 내부에 파일 로드 혹은 기본 핸들러 작동 유도
        repository = new YamlClassroomRepository();
        
        // 데이터 독립성을 보장하기 위해 테스트용 데이터를 명시적으로 save
        setupTestData();
    }

    private void setupTestData() {
        // 1. 정보공학관 101호: "Projector"(기본수량 1), "PC"(기본수량 1)
        Set<Equipment> eq1 = new TreeSet<>();
        eq1.add(new Equipment("Projector"));
        eq1.add(new Equipment("PC"));
        Classroom room1 = new Classroom("정보공학관", "101", 30, eq1);
        repository.save(room1);

        // 2. 정보공학관 102호: "Projector"만 포함
        Set<Equipment> eq2 = new TreeSet<>();
        eq2.add(new Equipment("Projector"));
        Classroom room2 = new Classroom("정보공학관", "102", 40, eq2);
        repository.save(room2);

        // 3. 상영관 201호: "Beam Projector" 포함 (수량/상태 명시 생성자 테스트)
        Set<Equipment> eq3 = new TreeSet<>();
        eq3.add(new Equipment("Beam Projector", 2, false));
        Classroom room3 = new Classroom("상영관", "201", 100, eq3);
        repository.save(room3);
    }

    @Test
    @DisplayName("건물명 필터에 'ALL'이 들어오면 모든 건물의 강의실이 반환되어야 한다")
    void searchWithAllBuildings() {
        // Given & When
        List<Classroom> results = repository.searchClassrooms("ALL", null);

        // Then
        // 테스트 셋에서 세팅한 최소 3개 이상의 강의실이 포함되어야 함
        assertTrue(results.size() >= 3);
        
        // 생성자 규칙에 의해 id가 올바르게 조합되어 포함되었는지 확인
        assertTrue(results.stream().anyMatch(c -> c.getId().equals("정보공학관-101")));
        assertTrue(results.stream().anyMatch(c -> c.getId().equals("상영관-201")));
    }

    @Test
    @DisplayName("특정 건물명 지정 시 해당 건물에 속한 강의실만 필터링되어야 한다")
    void searchWithSpecificBuilding() {
        // Given & When
        List<Classroom> results = repository.searchClassrooms("정보공학관", null);

        // Then
        assertFalse(results.isEmpty());
        for (Classroom classroom : results) {
            assertEquals("정보공학관", classroom.getBuilding());
        }
        // 정보공학관 소속으로 등록한 101호, 102호가 존재해야 함
        assertTrue(results.stream().anyMatch(c -> c.getRoomNumber().equals("101")));
        assertTrue(results.stream().anyMatch(c -> c.getRoomNumber().equals("102")));
    }

    @Test
    @DisplayName("여러 기자재 이름을 지정했을 때, 지정된 기자재가 전부(AND 조건) 있는 강의실만 반환되어야 한다")
    void searchWithMultipleEquipmentAndCondition() {
        // Given: Projector와 PC를 둘 다 포함해야 함
        List<String> requiredEquipments = Arrays.asList("Projector", "PC");

        // When
        List<Classroom> results = repository.searchClassrooms("ALL", requiredEquipments);

        // Then
        // 두 기자재를 다 가진 방은 '정보공학관-101' 하나뿐이어야 함
        assertEquals(1, results.size());
        Classroom matchedRoom = results.get(0);
        assertEquals("정보공학관-101", matchedRoom.getId());
        
        // 반환된 강의실의 수용인원(getCapacity) 검증
        assertEquals(30.0, matchedRoom.getCapacity());
    }

    @Test
    @DisplayName("기자재 조건이 null이거나 비어있을 경우 기자재 필터링을 건너뛰고 건물 필터만 적용되어야 한다")
    void searchWithEmptyOrNullEquipmentList() {
        // Given & When
        List<Classroom> resultsWithNull = repository.searchClassrooms("정보공학관", null);
        List<Classroom> resultsWithEmpty = repository.searchClassrooms("정보공학관", Collections.emptyList());

        // Then
        assertEquals(resultsWithNull.size(), resultsWithEmpty.size());
        // 정보공학관의 101, 102호가 다 나와야 하므로 최소 2개 이상
        assertTrue(resultsWithNull.size() >= 2);
    }

    @Test
    @DisplayName("검색 필터에 'NONE', 공백, null 등이 섞여있어도 유효한 기자재 이름으로만 필터링되어야 한다")
    void searchWithInvalidEquipmentElements() {
        // Given: 유효하지 않은 문자열들과 유효한 "Projector" 혼합
        List<String> equipmentFilters = Arrays.asList("NONE", "   ", null, "Projector");

        // When
        List<Classroom> results = repository.searchClassrooms("정보공학관", equipmentFilters);

        // Then
        // "Projector"만 유효 필터로 걸러져 101호, 102호 둘 다 나와야 함
        assertEquals(2, results.size());
        assertTrue(results.stream().anyMatch(c -> c.getRoomNumber().equals("101")));
        assertTrue(results.stream().anyMatch(c -> c.getRoomNumber().equals("102")));
    }
}