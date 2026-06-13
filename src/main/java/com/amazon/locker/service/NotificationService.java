package com.amazon.locker.service;

/** Sends SMS/email/push notifications (stubbed to console here). */
public class NotificationService {
    public void notifyUser(String to, String message) {
        System.out.println("  [NOTIFY -> " + to + "] " + message);
    }
}
