package kr.ac.deu.cse.crs.server.service.auth;

import kr.ac.deu.cse.crs.server.core.domain.User;
import kr.ac.deu.cse.crs.server.core.repository.AuthRepository;
import kr.ac.deu.cse.crs.server.persistence.YamlFileHandler;

import java.util.HashMap;
import java.util.Optional;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class YamlAuthRepository implements AuthRepository {
    // 유저 데이터 리스트 불러오기
    /** 유저 데이터를 저장하는 해시맵 */
    private final HashMap<String, User> userMap;
    /** 유저 데이터를 쓰고 읽을 YAML 핸들러 */
    private final YamlFileHandler<User[]> handler;

    private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();
    private final Lock readLock = rwLock.readLock();   // 조회용 락, 다른 진입 허용
    private final Lock writeLock = rwLock.writeLock(); // 생성/수정용 락, 독점 진입만 허용

    public YamlAuthRepository(String fileName) {
        userMap = new HashMap<>();
        handler = new YamlFileHandler<>(User[].class, fileName);

        Optional<User[]> loadedData = handler.findSafe();
        if(loadedData.isPresent()) {
            for(User user : loadedData.get()) {
                userMap.put(user.getId(), user);
            }
            System.out.println("[UserRepository] 기존 유저 데이터 " + userMap.size() + "명 로드 완료.");
        }
        else {
            System.out.println("[UserRepository] 기존 데이터가 없습니다. 새로운 빈 저장소로 시작합니다.");
        }
    }

    // 유저 데이터를 배열로 변환 후 YAML 저장
    private void saveData() {
        User[] userArray = userMap.values().toArray(new User[0]);
        handler.save(userArray);
    }

    @Override
    public void create(User user) {
        writeLock.lock();
        try {
            userMap.put(user.getId(), user);
            saveData();
        } finally {
            writeLock.unlock();
        }
    }

    @Override
    public void delete(String id) {
        writeLock.lock();
        try {
            userMap.remove(id);
            saveData();
        } finally {
            writeLock.unlock();
        }
    }

    @Override
    public User findById(String id) {
        readLock.lock();
        try {
            return userMap.get(id);
        } finally {
            readLock.unlock();
        }
    }
}
