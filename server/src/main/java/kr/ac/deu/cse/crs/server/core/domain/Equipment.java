package kr.ac.deu.cse.crs.server.core.domain;

import java.util.Objects;

public class Equipment implements Comparable<Equipment> {
    private final String name; // 기자재 명칭 (예: 빔 프로젝터)
    private int quantity;      // 수량
    private boolean isBroken;  // 고장 여부

    public Equipment(String name, int quantity, boolean isBroken) {
        if(name == null || name.isBlank()) {
            throw new IllegalArgumentException("기자재 이름은 필수입니다.");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("기자재 수량은 최소 1개 이상이어야 합니다.");
        }
        this.name = name;
        this.quantity = quantity;
        this.isBroken = isBroken;
    }

    // 고장 여부 미입력 처리를 위한 체이닝 (default: 정상)
    public Equipment(String name, int quantity) {
        this(name, quantity, false);
    }

    // ★ 추가된 부분: Room.yaml처럼 이름만 전달될 경우, 기본 수량을 1개(정상 상태)로 주입하는 체이닝 생성자입니다.
    public Equipment(String name) {
        this(name, 1, false);
    }

    // Getter, Setter
    public String getName() {
        return name;
    }
    public int getQuantity() {
        return quantity;
    }
    public boolean isBroken() {
        return isBroken;
    }
    public void setBroken(boolean broken) {
        isBroken = broken;
    }
    public void setQuantity(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("기자재 수량은 최소 1개 이상이어야 합니다.");
        }
        this.quantity = quantity;
    }

    /** 정렬 기준: 이름순 */
    @Override
    public int compareTo(Equipment other) {
        return this.name.compareTo(other.name);
    }

    /** 이름이 같으면 동일한 기자재로 판단 (중복 방지) */
    @Override
    public boolean equals(Object o) {
        if(this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Equipment that = (Equipment) o;
        return Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }
}