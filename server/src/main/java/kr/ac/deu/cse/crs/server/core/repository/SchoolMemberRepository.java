package kr.ac.deu.cse.crs.server.core.repository;

import kr.ac.deu.cse.crs.server.core.domain.Role;
import kr.ac.deu.cse.crs.server.core.domain.SchoolMember;

import java.util.List;
import java.util.Optional;

public interface SchoolMemberRepository {
    /** 명단에 존재하는 전체 인원 조회 */
    List<SchoolMember> findAll();
    /** 특정 신분(학생, 교수, 조교)의 예약 목록만 조회 */
    List<SchoolMember> findByRole(Role role);
    /** ID(학번 또는 교번)으로 특정 인원 조회 */
    Optional<SchoolMember> findById(String memberId);
    /** 신규 인원 저장 및 업데이트 */
    void save(SchoolMember schoolMember);
}
