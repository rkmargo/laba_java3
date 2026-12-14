/** Бронь на несколько соседних мест одного ряда. */
public class Booking {
    public enum Status { PENDING, PAID, CANCELLED, EXPIRED }

    private final long id;
    private final String user;
    private final int row;
    private final int firstSeat;
    private final int count;
    private final long deadlineNanos;
    // меняется только под блокировкой BookingService
    private volatile Status status = Status.PENDING;

    Booking(long id, String user, int row, int firstSeat, int count, long deadlineNanos) {
        this.id = id;
        this.user = user;
        this.row = row;
        this.firstSeat = firstSeat;
        this.count = count;
        this.deadlineNanos = deadlineNanos;
    }

    public long id() { return id; }
    public String user() { return user; }
    public int row() { return row; }
    public int firstSeat() { return firstSeat; }
    public int count() { return count; }
    public Status status() { return status; }

    void setStatus(Status status) { this.status = status; }

    boolean isOverdue() {
        return System.nanoTime() - deadlineNanos >= 0;
    }

    @Override
    public String toString() {
        return "бронь №" + id + " (ряд " + row + ", места " + firstSeat
                + "-" + (firstSeat + count - 1) + ")";
    }
}
