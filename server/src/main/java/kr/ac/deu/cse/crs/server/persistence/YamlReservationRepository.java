package kr.ac.deu.cse.crs.server.persistence;

import kr.ac.deu.cse.crs.server.core.domain.Reservation;
import kr.ac.deu.cse.crs.server.core.domain.Status;
import kr.ac.deu.cse.crs.server.core.repository.ReservationRepository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;

/**
 * 예약 도메인 데이터를 관리하는 YAML 기반 Repository
 * - 인메모리 캐싱과 디스크(YAML 파일) 간의 정합성 유지
 * - ReadWriteLock을 통해 멀티 스레드 환경 동시성 제어
 */
public class YamlReservationRepository implements ReservationRepository {
    private final YamlFileHandler<Reservation[]> yamlHandler;
    private final List<Reservation> memoryCache;

    private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();
    private final Lock readLock = rwLock.readLock();   
    private final Lock writeLock = rwLock.writeLock(); 

    public YamlReservationRepository() {
        this.yamlHandler = new YamlFileHandler<>(Reservation[].class, "reservations");
        this.memoryCache = loadInitialData();
    }

    @Override
    public List<Reservation> findAll() {
        readLock.lock();
        try {
            return new ArrayList<>(memoryCache);
        } finally {
            readLock.unlock();
        }
    }

    @Override
    public List<Reservation> findByStatus(Status status) {
        readLock.lock();
        try {
            return memoryCache.stream()
                    .filter(r -> r.getStatus() == status)
                    .collect(Collectors.toList());
        } finally {
            readLock.unlock();
        }
    }

    @Override
    public Optional<Reservation> findById(String reservationId) {
        if (reservationId == null) return Optional.empty();
        readLock.lock();
        try {
            // 네트워크 패킷 파싱 과정에서 발생할 수 있는 공백 문자 처리
            String cleanId = reservationId.trim();
            return memoryCache.stream()
                    .filter(r -> r.getReservationId().trim().equals(cleanId))
                    .findFirst();
        } finally {
            readLock.unlock();
        }
    }

    @Override
    public void save(Reservation reservation) {
        writeLock.lock();
        try {
            memoryCache.removeIf(r -> r.getReservationId().trim().equals(reservation.getReservationId().trim()));
            memoryCache.add(reservation);
            flushToDisk();
        } finally {
            writeLock.unlock();
        }
    }

    public boolean deleteById(String reservationId) {
        if (reservationId == null) return false;
        writeLock.lock();
        try {
            String cleanId = reservationId.trim();
            boolean isRemoved = memoryCache.removeIf(r -> r.getReservationId().trim().equals(cleanId));
            if (isRemoved) {
                flushToDisk(); 
            }
            return isRemoved;
        } finally {
            writeLock.unlock();
        }
    }

    private List<Reservation> loadInitialData() {
        return yamlHandler.findSafe()
                .map(arrays -> new ArrayList<>(Arrays.asList(arrays)))
                .orElse(new ArrayList<>());
    }

    private void flushToDisk() {
        yamlHandler.save(memoryCache.toArray(new Reservation[0]));
    }
}