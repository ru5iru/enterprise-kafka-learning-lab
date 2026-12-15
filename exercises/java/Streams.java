import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class Streams {
    record Event(String orderId, String type) {}

    public static void main(String[] args) {
        var events =
                List.of(
                        new Event("order-1", "Created"),
                        new Event("order-2", "Created"),
                        new Event("order-1", "Paid"));

        var paid = events.stream().filter(e -> e.type().equals("Paid")).map(Event::orderId).toList();
        System.out.println("paid orders: " + paid);

        var history =
                events.stream()
                        .collect(
                                Collectors.groupingBy(
                                        Event::orderId,
                                        TreeMap::new,
                                        Collectors.mapping(Event::type, Collectors.toList())));
        System.out.println("history:     " + history);
    }
}
