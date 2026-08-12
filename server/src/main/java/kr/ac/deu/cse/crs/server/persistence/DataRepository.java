package kr.ac.deu.cse.crs.server.persistence;

import java.util.Optional;

/**
 * 데이터 저장 및 로드를 위한 범용 인터페이스
 * 추후 YAML 파일에서 DBMS로 로직을 교체하기 편리해짐
 *
 * @param <T> 저장 및 로드할 데이터의 타입
 */
public interface DataRepository<T> {
    void save(T data);      // 데이터 저장
    T load();               // 데이터 불러오기
    Optional<T> findSafe(); // 데이터가 존재하지 않는 경우에도 안전하게 처리
}