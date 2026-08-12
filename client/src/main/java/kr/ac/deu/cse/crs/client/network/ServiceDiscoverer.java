package kr.ac.deu.cse.crs.client.network;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ServiceDiscoverer {
    private final String registryIp;
    private final int registryPort;

    public ServiceDiscoverer(String registryIp, int registryPort) {
        this.registryIp = registryIp;
        this.registryPort = registryPort;
    }

    // 서비스 이름을 주면 "IP:포트" 문자열을 반환하는 메서드
    public String discover(String serviceName) {
        try (Socket socket = new Socket(registryIp, registryPort);
             PrintWriter writer = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            // 게시판 서버에 주소 요청
            writer.println("DISCOVER|" + serviceName);

            // 게시판 서버로부터 ip, port 수신
            String response = reader.readLine();

            if (response != null && response.startsWith("SUCCESS")) {
                String[] parts = response.split("\\|");
                return parts[1];
            } else {
                System.err.println("[DISCOVER] 서비스 주소를 찾을 수 없습니다: " + response);
                return null;
            }

        } catch (Exception e) {
            System.err.println("[DISCOVER] 게시판 서버(Registry)와 통신 실패: " + e.getMessage());
            return null;
        }
    }
}