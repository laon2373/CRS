package kr.ac.deu.cse.crs.server.core.repository;

import kr.ac.deu.cse.crs.server.core.domain.Reservation;
import kr.ac.deu.cse.crs.server.core.domain.Status;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository {
    /** 시스템에 존재하는 전체 예약 목록 조회 */
    List<Reservation> findAll();
    /** 특정 상태(대기, 승인, 거부)의 예약 목록만 조회 */
    List<Reservation> findByStatus(Status status);
    /** 예약 ID로 특정 예약 단건 조회 */
    Optional<Reservation> findById(String reservationId);
    /** 예약 저장 및 업데이트 */
    void save(Reservation reservation);

    public boolean deleteById(String payload);
}
