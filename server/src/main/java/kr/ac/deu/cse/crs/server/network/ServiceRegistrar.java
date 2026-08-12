package kr.ac.deu.cse.crs.server.network;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ServiceRegistrar {
    private final String registryIp;
    private final int registryPort;

    public ServiceRegistrar(String registryIp, int registryPort) {
        this.registryIp = registryIp;
        this.registryPort = registryPort;
    }

    public boolean register(String serviceName, String myIp, int myPort) {
        try (Socket socket = new Socket(registryIp, registryPort);
             PrintWriter writer = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            String message = "REGISTER|" + serviceName + "|" + myIp + ":" + myPort;
            writer.println(message);
            System.out.println("[REGISTRAR] 게시판 서버에 등록 요청: " + message);

            String response = reader.readLine();
            System.out.println("[REGISTRAR] 게시판 서버 응답: " + response);

            return true;

        } catch (Exception e) {
            System.err.println("[REGISTRAR] 게시판 서버에 등록 실패 (서버가 켜져 있나요?): " + e.getMessage());
            return false;
        }
    }
}