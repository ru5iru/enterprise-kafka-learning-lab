public class Exceptions {
    // Checked: the compiler makes every caller deal with it.
    static class BrokerUnavailable extends Exception {
        BrokerUnavailable(String message) {
            super(message);
        }
    }

    static int attempts = 0;

    static void send() throws BrokerUnavailable {
        attempts++;
        if (attempts < 3) {
            throw new BrokerUnavailable("no answer on attempt " + attempts);
        }
    }

    public static void main(String[] args) {
        for (int i = 0; i < 5; i++) {
            try {
                send();
                System.out.println("sent on attempt " + attempts);
                break;
            } catch (BrokerUnavailable e) {
                System.out.println("retry: " + e.getMessage());
            }
        }

        // Unchecked: usually a programming mistake. Nothing forces you to catch it.
        try {
            Integer.parseInt("ten");
        } catch (NumberFormatException e) {
            System.out.println("bad input, retrying would not help");
        }
    }
}
