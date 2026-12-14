import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class Main {
    private static final long HOLD_MILLIS = 200;

    public static void main(String[] args) throws Exception {
        sameSeatsDemo();
        randomUsersDemo();
    }

    /** 20 потоков одновременно бронируют одни и те же места. */
    private static void sameSeatsDemo() throws Exception {
        System.out.println("=== Сценарий 1: борьба за одни и те же места ===");
        ExecutorService pool = Executors.newFixedThreadPool(20);
        try (BookingService service = new BookingService(new Hall(5, 8), HOLD_MILLIS)) {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 1; i <= 20; i++) {
                String user = "User-" + i;
                results.add(pool.submit(() -> {
                    start.await();
                    return service.reserve(user, 3, 4, 2).isPresent();
                }));
            }
            start.countDown();
            int winners = 0;
            for (Future<Boolean> f : results) {
                if (f.get()) {
                    winners++;
                }
            }
            System.out.println("Успешно забронировали: " + winners + " из 20 (ожидается 1)");
            System.out.println(service.renderHall());

            Thread.sleep(HOLD_MILLIS * 2); // ждём автоотмену
            System.out.println("Свободно мест после таймаута: "
                    + service.seatCount(SeatStatus.FREE) + " из 40\n");
        } finally {
            pool.shutdown();
        }
    }

    /** 30 пользователей со случайным поведением. */
    private static void randomUsersDemo() throws Exception {
        System.out.println("=== Сценарий 2: случайные пользователи ===");
        ExecutorService pool = Executors.newFixedThreadPool(30);
        try (BookingService service = new BookingService(new Hall(5, 8), HOLD_MILLIS)) {
            CountDownLatch start = new CountDownLatch(1);
            for (int i = 1; i <= 30; i++) {
                pool.execute(new Customer("User-" + i, service, start));
            }
            start.countDown();
            pool.shutdown();
            if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Потоки не завершились вовремя");
            }
            Thread.sleep(HOLD_MILLIS * 2);

            System.out.println();
            System.out.println(service.renderHall());
            System.out.println(service.statistics().report());

            int sold = service.statistics().soldSeats.get();
            int inHall = service.seatCount(SeatStatus.SOLD);
            System.out.println("Проверка: продано по статистике " + sold + ", в зале " + inHall
                    + (sold == inHall ? " - двойных продаж нет" : " - ОШИБКА"));
        } finally {
            pool.shutdownNow();
        }
    }
}
