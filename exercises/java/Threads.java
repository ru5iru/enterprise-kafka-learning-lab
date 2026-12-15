import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

public class Threads {
    static String send(String message) {
        sleep(200); // pretend this is a slow network
        return "stored " + message;
    }

    static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static void main(String[] args) {
        try (var pool = Executors.newFixedThreadPool(2)) {
            var reply = CompletableFuture.supplyAsync(() -> send("order-1"), pool);
            var printed = reply.thenAccept(result -> System.out.println(result));
            System.out.println("asked to send, not waiting");
            printed.join();
        }
        System.out.println("pool closed");
    }
}
