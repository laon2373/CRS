package kr.ac.deu.cse.crs.server.persistence;

import kr.ac.deu.cse.crs.server.core.domain.Role;
import kr.ac.deu.cse.crs.server.core.domain.SchoolMember;
import kr.ac.deu.cse.crs.server.core.repository.SchoolMemberRepository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;

public class YamlSchoolMemberRepository implements SchoolMemberRepository {
    private final YamlFileHandler<SchoolMember[]> yamlHandler;

    private final List<SchoolMember> memoryCache;

    private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();
    private final Lock readLock = rwLock.readLock();   // 조회용 락, 다른 진입 허용
    private final Lock writeLock = rwLock.writeLock(); // 생성/수정용 락, 독점 진입만 허용

    public YamlSchoolMemberRepository() {
        this.yamlHandler = new YamlFileHandler<>(SchoolMember[].class, "SchoolMember");
        this.memoryCache = loadInitialData();
    }

    @Override
    public List<SchoolMember> findAll() {
        readLock.lock();
        try {
            return new ArrayList<>(memoryCache);
        } finally {
            readLock.unlock();
        }
    }

    @Override
    public List<SchoolMember> findByRole(Role role) {
        readLock.lock();
        try {
            return memoryCache.stream()
                    .filter(r -> r.getRole() == role)
                    .collect(Collectors.toList());
        } finally {
            readLock.unlock();
        }
    }

    @Override
    public Optional<SchoolMember> findById(String memberId) {
        readLock.lock();
        try {
            return memoryCache.stream()
                    .filter(r -> r.getId().equals(memberId))
                    .findFirst();
        } finally {
            readLock.unlock();
        }
    }

    @Override
    public void save(SchoolMember schoolMember) {
        writeLock.lock();
        try {
            memoryCache.removeIf(m -> m.getId().equals(schoolMember.getId()));
            memoryCache.add(schoolMember);

            flushToDisk();
        } finally {
            writeLock.unlock();
        }
    }

    private List<SchoolMember> loadInitialData() {
        return yamlHandler.findSafe()
                .map(arrays -> new ArrayList<>(Arrays.asList(arrays)))
                .orElse(new ArrayList<>());
    }

    private void flushToDisk() {
        yamlHandler.save(memoryCache.toArray(new SchoolMember[0]));
    }
}
