import java.util.Arrays;

/**
 * Зрительный зал. Класс не потокобезопасен:
 * все обращения к нему идут из BookingService под блокировкой.
 * Ряды и места нумеруются с 1.
 */
public class Hall {
    private final SeatStatus[][] seats;

    public Hall(int rows, int seatsPerRow) {
        if (rows <= 0 || seatsPerRow <= 0) {
            throw new IllegalArgumentException("Размеры зала должны быть положительными");
        }
        seats = new SeatStatus[rows][seatsPerRow];
        for (SeatStatus[] row : seats) {
            Arrays.fill(row, SeatStatus.FREE);
        }
    }

    public int rows() {
        return seats.length;
    }

    public int seatsPerRow() {
        return seats[0].length;
    }

    public boolean isValidRange(int row, int firstSeat, int count) {
        return row >= 1 && row <= rows()
                && firstSeat >= 1 && count >= 1
                && count <= seatsPerRow() - firstSeat + 1;
    }

    public boolean isFree(int row, int firstSeat, int count) {
        for (int i = 0; i < count; i++) {
            if (seats[row - 1][firstSeat - 1 + i] != SeatStatus.FREE) {
                return false;
            }
        }
        return true;
    }

    public void setStatus(int row, int firstSeat, int count, SeatStatus status) {
        Arrays.fill(seats[row - 1], firstSeat - 1, firstSeat - 1 + count, status);
    }

    public int count(SeatStatus status) {
        int result = 0;
        for (SeatStatus[] row : seats) {
            for (SeatStatus s : row) {
                if (s == status) {
                    result++;
                }
            }
        }
        return result;
    }

    /** Схема зала: [ ] свободно, [R] бронь, [X] продано. */
    public String render() {
        StringBuilder sb = new StringBuilder("          ===== ЭКРАН =====\n");
        for (int r = 0; r < rows(); r++) {
            sb.append(String.format("Ряд %2d: ", r + 1));
            for (SeatStatus s : seats[r]) {
                sb.append(switch (s) {
                    case FREE -> "[ ]";
                    case RESERVED -> "[R]";
                    case SOLD -> "[X]";
                });
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}
