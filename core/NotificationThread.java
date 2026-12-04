package core;

<<<<<<< HEAD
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
=======
public class NotificationThread extends Thread {

    private String message;

    public NotificationThread(String message) {
        this.message = message;
    }

   
    public void run() {
        // Simulating background notification sending work
        for (int i = 1; i <= 3; i++) {
            System.out.println("[Notification] " + message + " (Sending..." + i + ")");
            try {
                Thread.sleep(1000); // delay for realism
            } catch (InterruptedException e) {
                System.out.println("Error in thread!");
            }
        }
        System.out.println("[Notification Sent Successfully!]");
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
    }
}
