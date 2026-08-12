# 강의실 예약 시스템 (Classroom Reservation System)

정상적인 시스템 구동을 위해 **반드시 아래에 안내된 순서대로 실행**해 주시길 바랍니다.

## 사전 요구사항 (Prerequisites)
* **Java:** JDK 21 이상
* **Build Tool:** Maven

---

## 시스템 실행 순서

본 시스템은 서비스 디스커버리 역할을 하는 '게시판 서버'를 거쳐 통신하므로 실행 순서가 매우 중요합니다. 프로젝트의 최상단 폴더를 IDE(IntelliJ, NetBeans 등)로 여신 후 다음 순서대로 구동해 주세요.

### 1. 게시판 서버 (Registry Server) 실행
메인 서버와 클라이언트를 중재하는 레지스트리 서버입니다. 가장 먼저 실행되어야 합니다.
* **모듈 위치:** `registry` 폴더
* **메인 클래스:** `RegistryServerMain`

### 2. 메인 서버 (Main Server) 실행
예약 비즈니스 로직 및 데이터 영속성을 처리하는 메인 시스템 서버입니다.
* **모듈 위치:** `server` 폴더
* **메인 클래스:** `kr.ac.deu.cse.crs.server.CrsServerMain`
* **참고:** 실행 시 자동으로 게시판 서버(Registry)에 자신의 IP와 포트를 등록합니다.

### 3. 클라이언트 (Client) 실행
학생, 교수, 조교가 실제 사용하는 GUI 프로그램입니다.
* **모듈 위치:** `client` 폴더
* **메인 클래스:** `kr.ac.deu.cse.crs.client.CrsClientMain`
* **참고:** 여러 명의 사용자 테스트를 원하실 경우, 클라이언트 프로그램을 다중으로 실행하시면 됩니다.

---

## 주요 설정 파일 안내
네트워크 연결 설정이 필요하신 경우 아래 파일을 확인해 주세요.
* **경로:** 최상단 또는 모듈 내 `registry.properties`
* 해당 파일에서 게시판 서버(Registry Server)와 메인 서버(Main Server)의 IP 및 Port 설정을 변경할 수 있습니다.