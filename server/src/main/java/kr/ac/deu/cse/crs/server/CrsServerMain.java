package kr.ac.deu.cse.crs.server;

import kr.ac.deu.cse.crs.server.core.repository.ClassroomRepository;
import kr.ac.deu.cse.crs.server.core.repository.ReservationRepository;
import kr.ac.deu.cse.crs.server.core.repository.SchoolMemberRepository;
import kr.ac.deu.cse.crs.server.network.CRS_Kernel_Gateway;
import kr.ac.deu.cse.crs.server.network.ServiceRegistrar;
import kr.ac.deu.cse.crs.server.network.SocketNotificationService;
import kr.ac.deu.cse.crs.server.persistence.YamlClassroomRepository;
import kr.ac.deu.cse.crs.server.persistence.YamlReservationRepository;
import kr.ac.deu.cse.crs.server.persistence.YamlSchoolMemberRepository;
import kr.ac.deu.cse.crs.server.service.auth.YamlAuthRepository;
import kr.ac.deu.cse.crs.server.service.auth.AuthService;
import kr.ac.deu.cse.crs.server.service.notification.NotificationService;
import kr.ac.deu.cse.crs.server.service.reservation.ReservationService;

import java.io.FileInputStream;
import java.net.InetAddress;
import java.util.Properties;

public class CrsServerMain {
    public static void main(String[] args) {
        System.out.println("[SYSTEM] CRS 서버 부팅을 시작합니다...");

        try {
            /**
             * ----------------------------------------------------------------
             * [예약 시스템] 인프라 및 서비스 레이어 생성
             * 인메모리 캐시 + 디스크
             * ----------------------------------------------------------------
             */
            ReservationRepository sharedRepository = new YamlReservationRepository();
            ClassroomRepository classroomRepository = new YamlClassroomRepository();
            NotificationService notificationService = new SocketNotificationService();
            ReservationService assistantService = new ReservationService(sharedRepository,
                                                                         classroomRepository,
                                                                         notificationService);

            /**
             * ----------------------------------------------------------------
             * [인증 시스템]
             * ----------------------------------------------------------------
             */
            YamlAuthRepository yamlAuthRepository = new YamlAuthRepository("users");
            // 학사 명부 로드
            SchoolMemberRepository schoolMemberRepository = new YamlSchoolMemberRepository();
            // 핵심 비즈니스 로직 의존성 주입
            AuthService authService = new AuthService(yamlAuthRepository, schoolMemberRepository);

            /**
             * ----------------------------------------------------------------
             * [네트워크 세팅] Port, IP 정보 설정
             * ----------------------------------------------------------------
             */
            //String myIp = InetAddress.getLocalHost().getHostAddress();
            String myIp = "0.0.0.0";
            int myPort = 8080;
            String serverIp = "";
            boolean isPortAvailable = false;

            // 8080번 포트부터 호트 한계선까지 빈 포트를 찾을 때까지 탐색
            while (!isPortAvailable && myPort <= 65535) {
                try (java.net.ServerSocket ignored = new java.net.ServerSocket(myPort)) {
                    // 빈 포트 발견 (소켓이 정상적으로 열림)
                    isPortAvailable = true;
                } catch (java.io.IOException e) {
                    // 이미 사용 중이라면 에러가 발생해서 여기로 옴
                    System.out.println("[Warning] 포트 " + myPort + "가 이미 사용 중입니다. 다음 포트를 시도합니다.");
                    myPort++; // 포트 번호 1 증가시키고 다시 시도
                }
            }

            System.out.println("[Server] 호스트 IP 고정 완료: " + myIp + " (Port: " + myPort + ")");

            /**
             * ----------------------------------------------------------------
             * [게시판 서버 접속 준비] 게시판 서버 Port, IP 로드
             * ----------------------------------------------------------------
             */
            // registry.properties에서 Registry 정보 읽어오기
            Properties props = new Properties();
            String registryIp = "";
            int registryPort = 0;

            try (FileInputStream fis = new FileInputStream("registry.properties")) {
                props.load(fis);
                //registryIp = props.getProperty("registry.ip", "");
                registryIp = "0.0.0.0";
                String portStr = props.getProperty("registry.port", "");
                serverIp = props.getProperty("server.ip", "");

                if(registryIp.isEmpty() || portStr.isEmpty()) {
                    System.err.println("[SYSTEM] FATAL: registry.properties 내에 IP 또는 Port 정보가 누락되었습니다.");
                    System.exit(1); // 레지스터 ip 정보가 없는 경우 서버 실행을 중단
                }

                registryPort = Integer.parseInt(portStr);
                System.out.println("[SYSTEM] registry.properties 파일 로드 성공!");
                System.out.println("[SYSTEM] registry IP: " + registryIp);
                System.out.println("[SYSTEM] registry Port: " + portStr);
                System.out.println("[SYSTEM] server IP: " + serverIp);
                System.out.println("======================================");
            } catch (Exception e) {
                System.out.println("[SYSTEM] registry.properties 파일을 찾을 수 없어 기본값(127.0.0.1:9000)을 사용합니다.");
                registryIp = "127.0.0.1";
                registryPort = 9000;
            }

            ServiceRegistrar registrar = new ServiceRegistrar(registryIp, registryPort);
            if(!registrar.register("CRS_Assistant", serverIp, myPort)){
                System.out.println("[SYSTEM] registry 서버 접속에 실패했습니다.");
                System.exit(1); // 게시판 서버에 접속하지 못 한 경우 서버 실행을 중단
            }

            /**
             * ----------------------------------------------------------------
             * [게이트웨이 가동]
             * ----------------------------------------------------------------
             */
            CRS_Kernel_Gateway gateway = new CRS_Kernel_Gateway(
                    myPort,
                    assistantService,
                    authService
            );

            // 서버 소켓 오픈 및 클라이언트 대기열 가동
            gateway.start();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
