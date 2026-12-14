import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Сервис бронирования. Проверка мест и их изменение выполняются под одной
 * блокировкой, поэтому одно место нельзя продать дважды.
 */
public class BookingService implements AutoCloseable {
    private final Hall hall;
    private final long holdMillis;
    private final ReentrantLock lock = new ReentrantLock(true);
    private final Map<Long, Booking> bookings = new HashMap<>();
    private final Statistics stats = new Statistics();
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();
    private long nextId = 1;

    public BookingService(Hall hall, long holdMillis) {
        this.hall = hall;
        this.holdMillis = holdMillis;
    }

    /** Бронирует конкретные соседние места. Пусто, если это невозможно. */
    public Optional<Booking> reserve(String user, int row, int firstSeat, int count) {
        lock.lock();
        try {
            stats.requests.incrementAndGet();
            if (!hall.isValidRange(row, firstSeat, count) || !hall.isFree(row, firstSeat, count)) {
                stats.rejected.incrementAndGet();
                return Optional.empty();
            }
            return Optional.of(createBooking(user, row, firstSeat, count));
        } finally {
            lock.unlock();
        }
    }

    /** Находит и бронирует первые подходящие соседние места в любом ряду. */
    public Optional<Booking> reserveAny(String user, int count) {
        lock.lock();
        try {
            stats.requests.incrementAndGet();
            for (int row = 1; row <= hall.rows(); row++) {
                for (int seat = 1; hall.isValidRange(row, seat, count); seat++) {
                    if (hall.isFree(row, seat, count)) {
                        return Optional.of(createBooking(user, row, seat, count));
                    }
                }
            }
            stats.rejected.incrementAndGet();
            return Optional.empty();
        } finally {
            lock.unlock();
        }
    }

    // вызывается только под блокировкой
    private Booking createBooking(String user, int row, int firstSeat, int count) {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(holdMillis);
        Booking booking = new Booking(nextId++, user, row, firstSeat, count, deadline);
        hall.setStatus(row, firstSeat, count, SeatStatus.RESERVED);
        bookings.put(booking.id(), booking);
        stats.reserved.incrementAndGet();
        timer.schedule(() -> expire(booking.id()), holdMillis, TimeUnit.MILLISECONDS);
        return booking;
    }

    /** Подтверждение оплаты. false, если бронь чужая, отменена или просрочена. */
    public boolean confirmPayment(long bookingId, String user) {
        lock.lock();
        try {
            Booking b = findPending(bookingId, user);
            if (b == null) {
                return false;
            }
            if (b.isOverdue()) {
                release(b, Booking.Status.EXPIRED);
                return false;
            }
            b.setStatus(Booking.Status.PAID);
            hall.setStatus(b.row(), b.firstSeat(), b.count(), SeatStatus.SOLD);
            stats.paid.incrementAndGet();
            stats.soldSeats.addAndGet(b.count());
            return true;
        } finally {
            lock.unlock();
        }
    }

    /** Отмена неоплаченной брони самим пользователем. */
    public boolean cancel(long bookingId, String user) {
        lock.lock();
        try {
            Booking b = findPending(bookingId, user);
            if (b == null) {
                return false;
            }
            release(b, Booking.Status.CANCELLED);
            return true;
        } finally {
            lock.unlock();
        }
    }

    private void expire(long bookingId) {
        lock.lock();
        try {
            Booking b = bookings.get(bookingId);
            if (b != null && b.status() == Booking.Status.PENDING) {
                release(b, Booking.Status.EXPIRED);
                System.out.println("[таймер] " + b + " пользователя " + b.user()
                        + " отменена: не оплачена вовремя");
            }
        } finally {
            lock.unlock();
        }
    }

    private Booking findPending(long bookingId, String user) {
        Booking b = bookings.get(bookingId);
        boolean ok = b != null && b.user().equals(user) && b.status() == Booking.Status.PENDING;
        return ok ? b : null;
    }

    private void release(Booking b, Booking.Status reason) {
        b.setStatus(reason);
        hall.setStatus(b.row(), b.firstSeat(), b.count(), SeatStatus.FREE);
        (reason == Booking.Status.EXPIRED ? stats.expired : stats.cancelled).incrementAndGet();
    }

    public String renderHall() {
        lock.lock();
        try {
            return hall.render();
        } finally {
            lock.unlock();
        }
    }

    public int seatCount(SeatStatus status) {
        lock.lock();
        try {
            return hall.count(status);
        } finally {
            lock.unlock();
        }
    }

    public Statistics statistics() {
        return stats;
    }

    @Override
    public void close() {
        timer.shutdownNow();
    }
}
