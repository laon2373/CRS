package kr.ac.deu.cse.crs.server.network;

import kr.ac.deu.cse.crs.server.service.notification.NotificationService;

public class SocketNotificationService implements NotificationService {
    @Override
    public void sendPushMessage(String userId, String message) {
        SessionManager.sendPushMessage(userId, message);
    }
}
