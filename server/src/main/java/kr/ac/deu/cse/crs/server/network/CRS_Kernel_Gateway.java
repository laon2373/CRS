package kr.ac.deu.cse.crs.server.network;

import kr.ac.deu.cse.crs.server.service.auth.AuthService;
import kr.ac.deu.cse.crs.server.service.reservation.ReservationService;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CRS_Kernel_Gateway {
    private final int port;
    private final ReservationService reservationService;
    private final AuthService authService;

    // 동시 접속자가 최대 100명인 스레드 풀
    private final ExecutorService threadPool = Executors.newFixedThreadPool(100);
    private boolean isRunning = true;

    // 의존성 주입
    public CRS_Kernel_Gateway(int port, ReservationService reservationService, AuthService authService) {
        this.port = port;
        this.reservationService = reservationService;
        this.authService = authService;
    }

    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("[SERVER] === CRS 커널 게이트웨이가 가동되었습니다. (포트: " + port + ") ===");

            while (isRunning) {
                // 클라이언트 접속 대기
                Socket clientSocket = serverSocket.accept();
                System.out.println("[SERVER] 새 클라이언트 연결됨: " + clientSocket.getRemoteSocketAddress());

                ClientSession session = new ClientSession(clientSocket, reservationService, authService);

                threadPool.submit(session);
            }
        } catch (IOException e) {
                System.err.println("[SERVER] 게이트웨이 구동 중 예외 발생: " + e.getMessage());
            } finally {
                threadPool.shutdown();
            }
        }

        public void stop() {
            this.isRunning = false;
        }
    }
