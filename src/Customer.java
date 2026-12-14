import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;

/** Пользователь: бронирует места, затем платит, отменяет или бездействует. */
public class Customer implements Runnable {
    private final String name;
    private final BookingService service;
    private final CountDownLatch start;

    public Customer(String name, BookingService service, CountDownLatch start) {
        this.name = name;
        this.service = service;
        this.start = start;
    }

    @Override
    public void run() {
        try {
            start.await(); // все пользователи стартуют одновременно
            ThreadLocalRandom random = ThreadLocalRandom.current();
            int count = random.nextInt(1, 4);

            Optional<Booking> result = random.nextBoolean()
                    ? service.reserveAny(name, count)
                    : service.reserve(name, random.nextInt(1, 6), random.nextInt(1, 9), count);

            if (result.isEmpty()) {
                System.out.println(name + ": места недоступны");
                return;
            }
            Booking booking = result.get();
            System.out.println(name + ": создана " + booking);
            Thread.sleep(random.nextInt(50, 300)); // "раздумывает"

            int action = random.nextInt(10);
            if (action < 6) {
                boolean paid = service.confirmPayment(booking.id(), name);
                System.out.println(name + (paid ? ": оплатил " : ": не успел оплатить ") + booking);
            } else if (action < 8 && service.cancel(booking.id(), name)) {
                System.out.println(name + ": отменил " + booking);
            } else {
                System.out.println(name + ": не стал оплачивать " + booking);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
