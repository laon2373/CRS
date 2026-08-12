package kr.ac.deu.cse.crs.client;

import kr.ac.deu.cse.crs.client.network.NetworkClient;
import kr.ac.deu.cse.crs.client.network.ServiceDiscoverer;
import kr.ac.deu.cse.crs.client.view.MainFrame;

import javax.swing.SwingUtilities;
import java.io.InputStream;
import java.util.Properties;

public class CrsClientMain {
    public static void main(String[] args) {
         System.out.println("[SYSTEM] now server directory: " + System.getProperty("user.dir"));
        try {
            // registry.properties에서 Registry 정보 읽어오기
            Properties props = new Properties();
            String registryIp = "";
            int registryPort = 0;

            try (InputStream is = CrsClientMain.class.getResourceAsStream("/registry.properties")) {
                
                if (is == null) {
                    throw new Exception("JAR 내부에 registry.properties 파일이 없습니다!");
                }
                
                props.load(is);
                registryIp = props.getProperty("registry.ip", "");
                String portStr = props.getProperty("registry.port", "");

                if(registryIp.isEmpty() || portStr.isEmpty()) {
                    System.err.println("[SYSTEM] FATAL: registry.properties 내에 정보가 누락되었습니다.");
                    System.exit(1);
                }
                
                registryPort = Integer.parseInt(portStr);
                System.out.println("[CLIENT] 레지스트리 서버 정보 로드 완료! (" + registryIp + ":" + registryPort + ")");

            } catch (Exception e) {
                System.out.println("[CLIENT] 에러: " + e.getMessage());
                System.exit(1);
            }

            // 클라우드에서 실행중인 게시판 서버로 접속
            ServiceDiscoverer discoverer = new ServiceDiscoverer(registryIp, registryPort);
            String targetAddress = discoverer.discover("CRS_Assistant");
            String localhost = "127.0.0.1";
            
            // 실패 시 테스트용 로컬 서버로 접속
            if(targetAddress == null || targetAddress.isEmpty()) {
                discoverer = new ServiceDiscoverer(localhost, registryPort);
                targetAddress = discoverer.discover("CRS_Assistant");
                // 테스트용 서버도 꺼져있는 경우
                if(targetAddress == null || targetAddress.isEmpty()) {
                    System.err.println("[SYSTEM] FATAL: 서버 주소를 찾을 수 없습니다.");
                    System.exit(1);
                }
            }

            System.out.println("[SYSTEM] 조교 서버 주소 확보 완료! -> " + targetAddress);

            // 주소 쪼개서 NetworkClient(상시 통신 모듈) 연결
            String[] parts = targetAddress.split(":");
            String serverIp = parts[0];
            int serverPort = Integer.parseInt(parts[1]);

            NetworkClient networkClient = new NetworkClient();
            // 클라우드 서버가 켜져있을 때 실제 서비스로 접속
            if (networkClient.connect(serverIp, serverPort)) {
                System.out.println("[SYSTEM] 강의실 예약 시스템에 접속되었습니다.");
                
                // UI 화면(MainFrame) 띄우고 networkClient 넘겨주기
                SwingUtilities.invokeLater(() -> {
                    MainFrame mainFrame = new MainFrame(networkClient);
                    mainFrame.setVisible(true);
                });
              // 클라우드 서버가 꺼져있을 때 테스트 환경으로 접속, localhost
            } else if(networkClient.connect(localhost, serverPort)) {
                System.out.println("[SYSTEM] 강의실 예약 시스템에 접속되었습니다.");
                
                SwingUtilities.invokeLater(() -> {
                    MainFrame mainFrame = new MainFrame(networkClient);
                    mainFrame.setVisible(true);
                });
                // 서비스용 서버, 테스트 환경 모두 없는 경우
            } else {
                System.err.println("[SYSTEM] FATAL: 서버 주소는 찾았으나 연결에 실패했습니다.");
                System.exit(1);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}