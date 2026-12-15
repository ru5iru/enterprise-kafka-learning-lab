import java.util.ArrayList;
import java.util.List;

public class Records {
    record Order(String id, List<String> items) {
        Order {
            items = List.copyOf(items); // keep our own unchangeable copy
        }
    }

    public static void main(String[] args) {
        var basket = new ArrayList<String>(List.of("book"));
        var order = new Order("order-1", basket);

        basket.add("pen");
        System.out.println("basket: " + basket);
        System.out.println("order:  " + order);
        System.out.println("equal:  " + order.equals(new Order("order-1", List.of("book"))));

        try {
            order.items().add("pen");
        } catch (UnsupportedOperationException e) {
            System.out.println("cannot change the order");
        }
    }
}
