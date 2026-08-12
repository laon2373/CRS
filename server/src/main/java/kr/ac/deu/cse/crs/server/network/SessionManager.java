package kr.ac.deu.cse.crs.server.network;

import java.io.PrintWriter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {
    // 학번/교번(String)을 키로, 그 사람과 연결된 파이프(PrintWriter)를 값으로 저장
    private static final Map<String, PrintWriter> activeSessions = new ConcurrentHashMap<>();

    // 1. 유저가 로그인하면 명부에 등록
    public static void addSession(String userId, PrintWriter writer) {
        activeSessions.put(userId, writer);
    }

    // 2. 유저가 로그아웃(연결 종료)하면 명부에서 삭제
    public static void removeSession(String userId) {
        if (userId != null) {
            activeSessions.remove(userId);
        }
    }

    // 3. 특정 유저에게 푸시 알림 쏘기 (태종이의 핵심 목표!)
    public static void sendPushMessage(String userId, String message) {
        PrintWriter writer = activeSessions.get(userId);
        if (writer != null) {
            writer.println(message);
            System.out.println("[PUSH 발송 완료] 대상: " + userId + " | 내용: " + message);
        } else {
            System.out.println("[PUSH 보류] 대상(" + userId + ")이 현재 오프라인 상태입니다.");
        }
    }
}