package airline.ui.page.search;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * [A 담당] 달력의 날짜 배치만 계산한다. Swing과 분리하여 독립 테스트할 수 있다.
 * 요일은 일요일부터 토요일까지 표시한다.
 */
public final class CalendarMonth {
    private CalendarMonth() { }

    /** 해당 월의 일요일 시작 달력 칸을 반환한다. 빈 칸은 null이다. */
    public static List<LocalDate> cells(YearMonth month) {
        int leading = month.atDay(1).getDayOfWeek().getValue() % 7;
        int count = ((leading + month.lengthOfMonth() + 6) / 7) * 7;
        List<LocalDate> result = new ArrayList<>(count);
        for (int i = 0; i < leading; i++) result.add(null);
        for (int day = 1; day <= month.lengthOfMonth(); day++) result.add(month.atDay(day));
        while (result.size() < count) result.add(null);
        return result;
    }

    /** 첫날·마지막 날을 모두 포함하는 날짜 범위 검사. */
    public static boolean within(LocalDate date, LocalDate first, LocalDate last) {
        return date != null && first != null && last != null
                && !date.isBefore(first) && !date.isAfter(last);
    }
}
