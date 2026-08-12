package kr.ac.deu.cse.crs.client.network;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class NetworkClient {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;

    // 동기식 응답(SUCCESS/FAIL)을 잠시 담아둠
    private final BlockingQueue<String> responseQueue = new LinkedBlockingQueue<>();

    // 서버 연결
    public boolean connect(String ip, int port) {
        try {
            socket = new Socket(ip, port);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            // 연결 성공 시 백그라운드 스레드 가동
            new Thread(this::listenToServer).start();
            System.out.println("[Client] 서버 연결 및 수신 스레드 가동 완료!");
            return true;
        } catch (Exception e) {
            System.err.println("[Client] 서버 연결 실패: " + e.getMessage());
            return false;
        }
    }

    // 백그라운드 수신 스레드
    private void listenToServer() {
        try {
            String message;
            while ((message = in.readLine()) != null) {
                System.out.println("[Client 수신] " + message);

                // 푸시 알림: 큐에 넣지 않고 즉시 화면에 출력
                if (message.startsWith("PUSH|")) {
                    handlePushNotification(message);
                }
                // 일반적인 요청에 대한 답장(SUCCESS/FAIL): 큐에 넣어서 대기
                else {
                    responseQueue.offer(message);
                }
            }
        } catch (IOException e) {
            System.out.println("[Client] 서버와의 연결이 끊어졌습니다.");
        }
    }

    // 3. 푸시 알림 처리 (화면 팝업 띄우기)
    private void handlePushNotification(String message) {
        // 예: PUSH|CANCEL|해당 시간에 다른 교수의 보강이 확정되었습니다.
        String[] tokens = message.split("\\|");
        if (tokens.length >= 3 && tokens[1].equals("CANCEL")) {
            String reason = tokens[2];

            // ★ 네트워크 스레드에서 UI를 띄울 때는 반드시 invokeLater 사용!
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(null,
                        "🚨 [예약 취소 알림]\n사유: " + reason,
                        "시스템 알림", JOptionPane.WARNING_MESSAGE);
            });
        }
    }

    // 4. 서버로 요청 쏘기 (버튼 누를 때 사용)
    public String sendRequest(String request) {
        try {
            responseQueue.clear(); // 혹시 남아있는 쓰레기 응답 청소
            out.println(request);  // 서버로 발사!

            // 큐에 답장이 들어올 때까지 쓰레드가 잠시 멈춰서 기다림 (완벽한 동기화)
            return responseQueue.take();
        } catch (InterruptedException e) {
            return "FAIL|통신 대기 중 인터럽트 발생";
        }
    }

    // 5. 종료
    public void disconnect() {
        try {
            if (socket != null) socket.close();
        } catch (Exception ignored) {}
    }
}