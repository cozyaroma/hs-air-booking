package airline.ui.page.search;

import airline.ui.UiTheme;
import airline.util.Formats;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * [A 담당] 재사용 가능한 Swing 날짜 선택 컴포넌트.
 * 입력 기능은 JPanel에 캡슐화하고, 선택된 날짜는 Consumer 콜백으로 부모 화면에 알린다.
 */
public final class CalendarPicker extends JPanel {
    private static final DateTimeFormatter BUTTON_FORMAT = DateTimeFormatter.ofPattern("yyyy.MM.dd (E)", Locale.KOREAN);
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy년 M월");

    private final JButton openButton;
    private final JPopupMenu popup = new JPopupMenu();
    private final JLabel monthTitle = UiTheme.heading("");
    private final JPanel days = new JPanel(new GridLayout(0, 7, 4, 4));
    private final JButton previous = UiTheme.secondaryButton("◀");
    private final JButton next = UiTheme.secondaryButton("▶");
    private final JLabel guide = UiTheme.muted("성인 1인 최저가(세금 포함) · 회색 날짜는 선택 불가");
    private final Consumer<LocalDate> onChanged;
    private final String placeholder;

    private LocalDate firstDate;
    private LocalDate lastDate;
    private LocalDate selectedDate;
    private LocalDate tripStart;
    private LocalDate tripEnd;
    private YearMonth visibleMonth;
    private Predicate<LocalDate> available = date -> true;
    private Function<LocalDate, OptionalLong> lowestPriceProvider = day -> OptionalLong.empty();

    public CalendarPicker(String placeholder, Consumer<LocalDate> onChanged) {
        super(new BorderLayout());
        this.placeholder = Objects.requireNonNull(placeholder);
        this.onChanged = Objects.requireNonNull(onChanged);
        setOpaque(false);
        openButton = UiTheme.secondaryButton(placeholder + "  ▾");
        openButton.addActionListener(e -> {
            if (firstDate == null || lastDate == null || firstDate.isAfter(lastDate)) return;
            visibleMonth = YearMonth.from(selectedDate != null ? selectedDate : firstDate);
            drawCalendar();
            popup.show(openButton, 0, openButton.getHeight());
        });
        add(openButton, BorderLayout.CENTER);

        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        monthTitle.setHorizontalAlignment(JLabel.CENTER);
        previous.getAccessibleContext().setAccessibleName("이전 달");
        next.getAccessibleContext().setAccessibleName("다음 달");
        previous.addActionListener(e -> changeMonth(-1));
        next.addActionListener(e -> changeMonth(1));
        header.add(previous, BorderLayout.WEST);
        header.add(monthTitle, BorderLayout.CENTER);
        header.add(next, BorderLayout.EAST);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBackground(UiTheme.CARD);
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        days.setOpaque(false);
        content.add(header, BorderLayout.NORTH);
        content.add(days, BorderLayout.CENTER);
        content.add(guide, BorderLayout.SOUTH);
        popup.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        popup.add(content);
    }

    public LocalDate getSelectedDate() {
        return selectedDate;
    }

    /** 서비스가 알려 준 검색 가능 날짜 범위로 제한한다. */
    public void setRange(LocalDate first, LocalDate last) {
        firstDate = first;
        lastDate = last;
        if (!isSelectable(selectedDate)) selectedDate = null;
        updateButton();
        if (visibleMonth != null) drawCalendar();
    }

    /** 항공권 스케줄·노선에 따른 실제 선택 가능 여부를 외부에서 전달받는다. */
    public void setAvailability(Predicate<LocalDate> available) {
        this.available = Objects.requireNonNull(available);
        if (!isSelectable(selectedDate)) selectedDate = null;
        updateButton();
        if (visibleMonth != null) drawCalendar();
    }

    /** 날짜별 최저가를 제공하는 공용 서비스 함수를 외부에서 주입한다. */
    public void setLowestPriceProvider(Function<LocalDate, OptionalLong> provider) {
        lowestPriceProvider = Objects.requireNonNull(provider);
        if (visibleMonth != null) drawCalendar();
    }

    /** 화면 재진입 시 날짜 유지·초기화를 위한 메서드. 사용자 이벤트는 발생시키지 않는다. */
    public void setSelectedDate(LocalDate date) {
        selectedDate = isSelectable(date) ? date : null;
        updateButton();
        if (visibleMonth != null) drawCalendar();
    }

    public boolean isSelectable(LocalDate date) {
        return CalendarMonth.within(date, firstDate, lastDate) && available.test(date);
    }

    /** 왕복 여정의 양 끝과 그 사이를 표시한다. 날짜의 선택 가능 여부는 검색 범위를 따른다. */
    void setTripDates(LocalDate start, LocalDate end) {
        tripStart = start;
        tripEnd = end;
        guide.setText(start != null && end != null && !start.isAfter(end)
                ? "성인 1인 최저가(세금 포함) · 파란색은 왕복 여행 기간"
                : "성인 1인 최저가(세금 포함) · 회색 날짜는 선택 불가");
        if (popup.isVisible()) drawCalendar();
    }

    private void changeMonth(int delta) {
        YearMonth candidate = visibleMonth.plusMonths(delta);
        if (firstDate != null && lastDate != null
                && !candidate.isBefore(YearMonth.from(firstDate))
                && !candidate.isAfter(YearMonth.from(lastDate))) {
            visibleMonth = candidate;
            drawCalendar();
        }
    }

    private void drawCalendar() {
        if (visibleMonth == null || firstDate == null || lastDate == null) return;
        monthTitle.setText(visibleMonth.format(MONTH_FORMAT));
        previous.setEnabled(visibleMonth.isAfter(YearMonth.from(firstDate)));
        next.setEnabled(visibleMonth.isBefore(YearMonth.from(lastDate)));
        days.removeAll();
        for (String heading : List.of("일", "월", "화", "수", "목", "금", "토")) {
            JLabel weekday = UiTheme.muted(heading);
            weekday.setHorizontalAlignment(JLabel.CENTER);
            days.add(weekday);
        }
        for (LocalDate date : CalendarMonth.cells(visibleMonth)) {
            if (date == null) {
                days.add(new JLabel(""));
                continue;
            }
            boolean inRange = CalendarMonth.within(date, firstDate, lastDate);
            boolean selectable = isSelectable(date);
            boolean selected = date.equals(selectedDate);
            boolean inTrip = CalendarMonth.within(date, tripStart, tripEnd);
            boolean tripEndpoint = inTrip && (date.equals(tripStart) || date.equals(tripEnd));
            OptionalLong price = selectable ? lowestPriceProvider.apply(date) : OptionalLong.empty();
            String priceText = price.isPresent() ? Formats.money(price.getAsLong()) : "-";
            String description = !inRange ? "선택 가능한 날짜 범위 밖"
                    : !selectable ? "예약 가능한 항공권 없음"
                    : price.isPresent() ? "성인 1인 최저가 " + priceText : "선택 가능";
            if (inTrip) {
                if (date.equals(tripStart) && date.equals(tripEnd)) description += " · 가는 날 및 오는 날";
                else if (date.equals(tripStart)) description += " · 가는 날";
                else if (date.equals(tripEnd)) description += " · 오는 날";
                else description += " · 왕복 여행 기간";
            }
            JButton day = UiTheme.secondaryButton("<html><center><b>" + date.getDayOfMonth()
                    + "</b><br><font size='-2'>" + priceText + "</font></center></html>");
            day.setToolTipText(description);
            day.getAccessibleContext().setAccessibleName(date.format(BUTTON_FORMAT) + " " + description
                    + (selected ? " · 선택됨" : ""));
            day.setFont(UiTheme.font(Font.PLAIN, 12));
            day.setFocusPainted(true);
            day.setEnabled(selectable);
            day.setBackground(selected ? UiTheme.PRIMARY
                    : inTrip ? UiTheme.PRIMARY_LIGHT : selectable ? UiTheme.CARD : UiTheme.BACKGROUND);
            day.setForeground(selected ? UiTheme.CARD : selectable ? UiTheme.TEXT : UiTheme.MUTED);
            day.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(selected || tripEndpoint ? UiTheme.PRIMARY : UiTheme.BORDER),
                    BorderFactory.createEmptyBorder(7, 6, 7, 6)));
            day.addActionListener(e -> {
                if (!isSelectable(date)) return;
                selectedDate = date;
                updateButton();
                popup.setVisible(false);
                onChanged.accept(date);
            });
            days.add(day);
        }
        days.revalidate();
        days.repaint();
        popup.pack();
    }

    private void updateButton() {
        openButton.setText(selectedDate == null ? placeholder + "  ▾" : selectedDate.format(BUTTON_FORMAT) + "  ▾");
        openButton.setEnabled(firstDate != null && lastDate != null && !firstDate.isAfter(lastDate));
    }
}
