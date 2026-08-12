package kr.ac.deu.cse.crs.registry;

import kr.ac.deu.cse.crs.registry.RegistrySession;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RegistryServerMain {
    private static String myIp;
    private static final int PORT = 9000;
    private static final Map<String, String> routingTable = new ConcurrentHashMap<>();

    private static final ExecutorService threadPool = Executors.newFixedThreadPool(20);

    public static void main(String[] args) {
        try {
            //myIp = InetAddress.getLocalHost().getHostAddress();
            myIp = "0.0.0.0";
        } catch(Exception e) {
            e.printStackTrace();
        }
        System.out.println("==================================================");
        System.out.println("[REGISTRY] 서비스 디스커버리 게시판 서버 가동");
        System.out.println("바인딩 IP : " + myIp);
        System.out.println("오픈 포트 : " + PORT);
        System.out.println("==================================================");
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();

                RegistrySession session = new RegistrySession(clientSocket, routingTable);
                threadPool.submit(session);
            }
        } catch (IOException e) {
            System.err.println("[REGISTRY] 서버 구동 중 예외 발생: " + e.getMessage());
        } finally {
            threadPool.shutdown();
        }
    }
}
