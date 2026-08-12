package kr.ac.deu.cse.crs.registry;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Map;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class RegistrySession implements Runnable {
    private final Socket socket;
    private final Map<String, String> routingTable;

    public RegistrySession(Socket socket, Map<String, String> routingTable) {
        this.socket = socket;
        this.routingTable = routingTable;
    }

    @Override
    public void run() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter writer = new PrintWriter(socket.getOutputStream(), true)) {

            String inputLine = reader.readLine();
            if (inputLine == null) return;

            System.out.println("[REGISTRY 수신] " + inputLine);
            String[] tokens = inputLine.split("\\|");
            String command = tokens[0];

            switch (command) {
                case "REGISTER":
                    // 예: REGISTER|CRS_Assistant|192.168.0.5:8080
                    String serviceName = tokens[1];
                    String address = tokens[2];

                    routingTable.put(serviceName, address);
                    System.out.println("[REGISTRY 등록 완료] " + serviceName + " -> " + address);
                    writer.println("SUCCESS|등록되었습니다.");
                    break;

                case "DISCOVER":
                    // 예: DISCOVER|CRS_Assistant
                    String targetService = tokens[1];
                    String targetAddress = routingTable.get(targetService);

                    if (targetAddress != null) {
                        writer.println("SUCCESS|" + targetAddress);
                    } else {
                        writer.println("FAIL|등록되지 않은 서비스입니다.");
                    }
                    break;

                default:
                    writer.println("FAIL|올바르지 않은 명령 규격입니다.");
                    break;
            }

        } catch (IOException e) {
            System.err.println("[REGISTRY 세션 에러] " + e.getMessage());
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {}
        }
    }
}