package kr.ac.deu.cse.crs.server.core.repository;

import kr.ac.deu.cse.crs.server.core.domain.User;

public interface AuthRepository {
    /** 새로운 유저(회원가입) 저장 */
    void create(User user);

    /** 유저 삭제 (탈퇴 등) */
    void delete(String id);

    /** 아이디로 유저 정보 단건 조회 */
    User findById(String id);
}