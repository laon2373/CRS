package kr.ac.deu.cse.crs.server.core.repository;

import kr.ac.deu.cse.crs.server.core.domain.Classroom;

import java.util.List;
import java.util.Optional;

public interface ClassroomRepository {
    /** 시스템에 등록된 전체 강의실 목록 조회 */
    List<Classroom> findAll();

    /** 강의실 고유 ID(건물명-호수)로 특정 강의실 단건 조회 */
    Optional<Classroom> findById(String id);

    /** 신규 강의실 추가 및 기존 강의실 정보(기자재 등) 업데이트 */
    void save(Classroom classroom);

    /** 필터 검색용 */
    List<Classroom> searchClassrooms(String building, List<String> equipmentNames);
}
