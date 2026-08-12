package kr.ac.deu.cse.crs.server.persistence;

import kr.ac.deu.cse.crs.server.core.domain.Classroom;
import kr.ac.deu.cse.crs.server.core.domain.Equipment;
import kr.ac.deu.cse.crs.server.core.repository.ClassroomRepository;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;

public class YamlClassroomRepository implements ClassroomRepository {
    private final YamlFileHandler<Classroom[]> yamlHandler;
    private final List<Classroom> memoryCache;

    private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();
    private final Lock readLock = rwLock.readLock();
    private final Lock writeLock = rwLock.writeLock();

    public YamlClassroomRepository() {
        this.yamlHandler = new YamlFileHandler<>(Classroom[].class, "classrooms");
        this.memoryCache = loadInitialData();
    }

    @Override
    public List<Classroom> findAll() {
        readLock.lock();
        try {
            return new ArrayList<>(memoryCache);
        } finally {
            readLock.unlock();
        }
    }

    @Override
    public Optional<Classroom> findById(String id) {
        if (id == null) return Optional.empty();
        readLock.lock();
        try {
            // 예약 팝업창 에러 해결: UI의 공백 띄어쓰기(" ")와 서버 DB의 하이픈("-")을 모두 제거하고 글자만 100% 매칭
            String normalizedInput = id.trim().replace(" ", "").replace("-", "");
            
            return memoryCache.stream()
                    .filter(c -> {
                        String normalizedTarget = c.getId().trim().replace(" ", "").replace("-", "");
                        return normalizedTarget.equals(normalizedInput);
                    })
                    .findFirst();
        } finally {
            readLock.unlock();
        }
    }

    @Override
    public void save(Classroom classroom) {
        writeLock.lock();
        try {
            memoryCache.removeIf(c -> c.getId().equals(classroom.getId()));
            memoryCache.add(classroom);
            flushToDisk();
        } finally {
            writeLock.unlock();
        }
    }

    @Override
    public List<Classroom> searchClassrooms(String building, List<String> equipmentNames) {
        readLock.lock();
        try {
            List<String> validReqNames = (equipmentNames == null) ? new ArrayList<>() :
                    equipmentNames.stream()
                            .filter(name -> name != null && !name.isBlank() && !name.equalsIgnoreCase("NONE"))
                            .collect(Collectors.toList());

            return memoryCache.stream()
                    .filter(c -> building.equals("ALL") || c.getBuilding().equals(building))
                    .filter(c -> {
                        if (validReqNames.isEmpty()) {
                            return true;
                        }

                        Set<String> roomEqNames = c.getEquipments().stream()
                                .map(Equipment::getName)
                                .collect(Collectors.toSet());

                        // 체크한 항목이 '전부' 구비된 강의실만 출력 (AND 조건)
                        return roomEqNames.containsAll(validReqNames);
                    })
                    .collect(Collectors.toList());
        } finally {
            readLock.unlock();
        }
    }

    private List<Classroom> loadInitialData() {
        List<Classroom> loadedRooms = new ArrayList<>();
        try {
            Yaml yaml = new Yaml();
            File file = new File("server/data/Room.yaml"); 
            if (!file.exists()) file = new File("data/Room.yaml");
            if (!file.exists()) file = new File("Room.yaml");

            if (!file.exists()) {
                System.err.println("[WARNING] Room.yaml 파일을 찾을 수 없어 기본 Handler로 초기화를 시도합니다.");
                return yamlHandler.findSafe()
                        .map(arrays -> new ArrayList<>(Arrays.asList(arrays)))
                        .orElse(new ArrayList<>());
            }

            try (InputStream inputStream = new FileInputStream(file)) {
                Map<String, Object> data = yaml.load(inputStream);
                
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> buildings = (List<Map<String, Object>>) data.get("buildings");
                
                if (buildings != null) {
                    for (Map<String, Object> bMap : buildings) {
                        String buildingName = (String) bMap.get("name");
                        
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> rooms = (List<Map<String, Object>>) bMap.get("rooms");
                        
                        if (rooms != null) {
                            for (Map<String, Object> rMap : rooms) {
                                String roomNumber = String.valueOf(rMap.get("number"));
                                int capacity = (Integer) rMap.get("capacity");
                                
                                @SuppressWarnings("unchecked")
                                List<String> eqList = (List<String>) rMap.get("equipment");
                                
                                Set<Equipment> eqSet = new TreeSet<>();
                                if (eqList != null) {
                                    for (String eqName : eqList) {
                                        eqSet.add(new Equipment(eqName));
                                    }
                                }
                                loadedRooms.add(new Classroom(buildingName, roomNumber, capacity, eqSet));
                            }
                        }
                    }
                }
            }
            System.out.println("[SYSTEM] Room.yaml 계층형 데이터 로드 완료! 총 " + loadedRooms.size() + "개 강의실 확보.");
        } catch (Exception e) {
            System.err.println("[ERROR] Room.yaml 파싱 실패: " + e.getMessage());
            e.printStackTrace();
        }
        return loadedRooms;
    }

    private void flushToDisk() {
        yamlHandler.save(memoryCache.toArray(new Classroom[0]));
    }
}