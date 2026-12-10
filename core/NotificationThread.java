package core;

import java.util.function.Consumer;

public class NotificationThread extends Thread {

    private final String message;
    private final Consumer<String> statusCallback;

    public NotificationThread(String message) {
        this(message, null);
    }

    public NotificationThread(String message, Consumer<String> statusCallback) {
        this.message = (message == null || message.trim().isEmpty())
                ? "Adoption Process Update"
                : message.trim();
        this.statusCallback = statusCallback;
    }

    @Override
    public void run() {
        for (int i = 1; i <= 3; i++) {
            String step = "[Notification] " + message + " (Sending... " + i + "/3)";
            System.out.println(step);
            if (statusCallback != null) {
                statusCallback.accept(step);
            }
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                String err = "[Notification] Interrupted while sending.";
                System.out.println(err);
                if (statusCallback != null) {
                    statusCallback.accept(err);
                }
                return;
            }
        }
        String done = "[Notification] Sent successfully: " + message;
        System.out.println(done);
        if (statusCallback != null) {
            statusCallback.accept(done);
        }
    }
}
