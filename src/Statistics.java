import java.util.concurrent.atomic.AtomicInteger;

/** Потокобезопасные счётчики. */
public class Statistics {
    final AtomicInteger requests = new AtomicInteger();
    final AtomicInteger reserved = new AtomicInteger();
    final AtomicInteger rejected = new AtomicInteger();
    final AtomicInteger paid = new AtomicInteger();
    final AtomicInteger cancelled = new AtomicInteger();
    final AtomicInteger expired = new AtomicInteger();
    final AtomicInteger soldSeats = new AtomicInteger();

    public String report() {
        return """
                ----- Статистика -----
                Запросов на бронирование:     %d
                  из них забронировано:       %d
                  отказов:                    %d
                Успешных (оплаченных) броней: %d
                Отменено пользователем:       %d
                Отменено по таймауту:         %d
                Неуспешных всего:             %d
                Продано мест:                 %d
                """.formatted(requests.get(), reserved.get(), rejected.get(), paid.get(),
                cancelled.get(), expired.get(),
                rejected.get() + cancelled.get() + expired.get(), soldSeats.get());
    }
}
