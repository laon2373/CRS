package kr.ac.deu.cse.crs.server.service.notification;

public interface NotificationService {
    void sendPushMessage(String userId, String message);
}
