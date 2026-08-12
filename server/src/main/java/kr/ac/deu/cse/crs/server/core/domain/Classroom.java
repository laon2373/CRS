package kr.ac.deu.cse.crs.server.core.domain;

import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

public class Classroom {
    private final String id; // 고유 식별자
    private final String building; // 건물명
    private final String roomNumber; // 호수
    private int maxCapacity; // 최대 수용 인원
    private final Set<Equipment> equipments; // 기자재 리스트

    public Classroom(String building, String roomNumber, int maxCapacity, Set<Equipment> equipments) {
        // 필수 값 검증
        if (building == null || building.isBlank()) throw new IllegalArgumentException("건물명은 필수입니다.");
        if (roomNumber == null || roomNumber.isBlank()) throw new IllegalArgumentException("호수는 필수입니다.");
        if (maxCapacity <= 0) throw new IllegalArgumentException("정원은 0보다 커야합니다.");

        // 검증 완료 후
        this.building = building;
        this.roomNumber = roomNumber;
        this.maxCapacity = maxCapacity;
        // 생성 시점에 자동으로 고유 id 부여
        this.id = building + "-" + roomNumber;

        this.equipments = (equipments != null) ? new TreeSet<>(equipments) : new TreeSet<>();
    }

    // Getter
    public String getId() {
        return id;
    }
    public String getBuilding() {
        return building;
    }
    public String getRoomNumber() {
        return roomNumber;
    }
    public int getMaxCapacity() {
        return maxCapacity;
    }
    // 외부에서의 무단 수정을 방지하기 위해 읽기 전용 뷰로 제공
    public Set<Equipment> getEquipments() {
        return Collections.unmodifiableSet(equipments);
    }

    // Setter
    public void setMaxCapacity(int maxCapacity) {
        this.maxCapacity = maxCapacity;
    }

    /** 강의실 내 기자재 추가 및 상태 업데이트 */
    public void UpdateEquipment(Equipment equipment) {
        if(equipment == null) return;
        this.equipments.remove(equipment);
        this.equipments.add(equipment);
    }

    // 에러를 뱉던 자동생성 코드를 정상적으로 수용인원을 반환
    public double getCapacity() {
        return this.maxCapacity; 
    }
}