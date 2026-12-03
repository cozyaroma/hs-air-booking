package airline.ui.page.search;

import airline.domain.flight.Flight;
import airline.domain.flight.TimeBand;
import airline.exception.AirlineException;
import airline.service.SearchCriteria;
import airline.service.SearchResult;
import airline.ui.AppContext;
import airline.ui.BasePanel;
import airline.ui.Screen;
import airline.ui.UiTheme;
import airline.util.Formats;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A 담당: 항공권 선택. 카드형 목록, 시간대 필터, 요금 정렬,
 * 왕복 오는 편 재필터링, 승객별 예상 합계 표시.
 */
public class FlightSelectPage extends BasePanel {
    private final DefaultListModel<Flight> outboundModel = new DefaultListModel<>();
    private final DefaultListModel<Flight> inboundModel = new DefaultListModel<>();
    private final JList<Flight> outboundList = new JList<>(outboundModel);
    private final JList<Flight> inboundList = new JList<>(inboundModel);

    private final JComboBox<Object> outboundBand = bandBox();
    private final JComboBox<Object> inboundBand = bandBox();
    private final JComboBox<String> outboundSort = sortBox();
    private final JComboBox<String> inboundSort = sortBox();
    private final JLabel outboundCount = UiTheme.muted("가는 편을 선택해 주세요.");
    private final JLabel inboundCount = UiTheme.muted("가는 편 선택 후 오는 편이 표시됩니다.");
    private final JLabel totalLabel = UiTheme.heading("항공권을 선택하면 예상 합계가 표시됩니다.");
    private final JLabel totalGuide = UiTheme.muted("좌석 선택·추가 수하물 요금은 포함되지 않습니다.");
    private final JLabel selectionLabel = UiTheme.muted("");
    private final JPanel lists = new JPanel(new GridLayout(1, 0, 14, 0));
    private final JPanel inboundPanel;
    private SearchResult shownResult;
    private boolean refreshing;

    public FlightSelectPage(AppContext app) {
        super(app, Screen.FLIGHT_SELECT);
        for (JList<Flight> list : List.of(outboundList, inboundList)) {
            list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            list.setFixedCellHeight(112);
            list.setCellRenderer(new FlightCardRenderer());
            list.setBackground(UiTheme.BACKGROUND);
            list.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));
        }

        outboundBand.addActionListener(e -> refreshOutbound());
        outboundSort.addActionListener(e -> refreshOutbound());
        inboundBand.addActionListener(e -> refreshInbound());
        inboundSort.addActionListener(e -> refreshInbound());
        outboundList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !refreshing) {
                refreshInbound();
            }
        });
        inboundList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !refreshing) updateTotal();
        });

        lists.setOpaque(false);
        lists.add(listPanel("가는 편", outboundList, outboundBand, outboundSort, outboundCount));
        inboundPanel = listPanel("오는 편", inboundList, inboundBand, inboundSort, inboundCount);

        JPanel summary = UiTheme.card(new BorderLayout(16, 0));
        JPanel summaryText = new JPanel(new BorderLayout(0, 4));
        summaryText.setOpaque(false);
        summaryText.add(totalLabel, BorderLayout.NORTH);
        summaryText.add(selectionLabel, BorderLayout.CENTER);
        summaryText.add(totalGuide, BorderLayout.SOUTH);
        JPanel summaryActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        summaryActions.setOpaque(false);
        summaryActions.add(FareGuide.button(this));
        summary.add(summaryText, BorderLayout.CENTER);
        summary.add(summaryActions, BorderLayout.EAST);
        selectionLabel.setVisible(false);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(lists, BorderLayout.CENTER);
        content.add(summary, BorderLayout.SOUTH);
        setContent(content);
        addBackButton();

        JButton next = UiTheme.primaryButton("다음: 승객 정보");
        next.addActionListener(e -> goNext());
        addFooterButton(next);
    }

    @Override
    protected void onShow() {
        SearchResult result = session().getSearchResult();
        if (result == null) return;
        setSubtitle(result.criteria().describe());
        // GridLayout은 숨긴 컴포넌트에도 칸을 배정하므로 편도에서는 오는 편을 목록 컨테이너에서 뺀다.
        if (result.criteria().isRoundTrip()) {
            if (inboundPanel.getParent() == null) lists.add(inboundPanel);
        } else {
            lists.remove(inboundPanel);
        }
        lists.revalidate();
        lists.repaint();

        refreshing = true;
        if (result != shownResult) {
            outboundList.clearSelection();
            inboundList.clearSelection();
            shownResult = result;
        }
        // onShow에서는 사용자가 조정한 필터를 초기화한다.
        outboundBand.setSelectedIndex(0);
        inboundBand.setSelectedIndex(0);
        outboundSort.setSelectedIndex(0);
        inboundSort.setSelectedIndex(0);
        refreshing = false;
        refreshOutbound();

        Flight savedOutbound = session().getOutbound();
        if (savedOutbound != null && outboundModel.contains(savedOutbound)) {
            outboundList.setSelectedValue(savedOutbound, true);
        }
        Flight savedInbound = session().getInbound();
        if (savedInbound != null && inboundModel.contains(savedInbound)) {
            inboundList.setSelectedValue(savedInbound, true);
        }
    }

    private void refreshOutbound() {
        if (refreshing || session().getSearchResult() == null) return;
        Flight oldSelected = outboundList.getSelectedValue();
        SearchResult result = session().getSearchResult();
        LocalDateTime now = app.getClock().now();
        List<Flight> candidates = result.outbound();
        if (result.criteria().isRoundTrip()) {
            candidates = candidates.stream()
                    .filter(flight -> result.inboundOptionsFor(flight).stream().anyMatch(inbound -> inbound.isBookable(now)))
                    .toList();
        }
        List<Flight> flights = filterAndSort(candidates, outboundBand, outboundSort, result.criteria());
        fill(outboundModel, flights);
        if (oldSelected != null && flights.contains(oldSelected)) outboundList.setSelectedValue(oldSelected, true);
        outboundCount.setText(flights.isEmpty() ? "선택한 시간대에 항공권이 없습니다."
                : "가는 편 " + flights.size() + "개");
        refreshInbound();
    }

    /** 선택한 가는 편과 연결 가능한 오는 편만 화면에 표시한다. */
    private void refreshInbound() {
        if (refreshing || session().getSearchResult() == null) return;
        SearchResult result = session().getSearchResult();
        if (!result.criteria().isRoundTrip()) {
            fill(inboundModel, List.of());
            updateTotal();
            return;
        }
        Flight selected = outboundList.getSelectedValue();
        Flight previous = inboundList.getSelectedValue();
        List<Flight> candidates = selected == null ? List.of() : result.inboundOptionsFor(selected);
        List<Flight> filtered = filterAndSort(candidates, inboundBand, inboundSort, result.criteria());
        fill(inboundModel, filtered);
        if (previous != null && filtered.contains(previous)) inboundList.setSelectedValue(previous, true);
        inboundCount.setText(selected == null ? "먼저 가는 편 항공권을 선택하세요."
                : "연결 가능한 오는 편 " + filtered.size() + "편");
        updateTotal();
    }

    private List<Flight> filterAndSort(List<Flight> source, JComboBox<Object> band,
                                        JComboBox<String> sort, SearchCriteria criteria) {
        Object chosenBand = band.getSelectedItem();
        LocalDateTime now = app.getClock().now();
        List<Flight> flights = new ArrayList<>();
        for (Flight flight : source) {
            if (flight.isBookable(now) && (!(chosenBand instanceof TimeBand) || chosenBand == flight.getTimeBand())) {
                flights.add(flight);
            }
        }
        int direction = sort.getSelectedIndex();
        Comparator<Flight> priceComparator = Comparator.comparingLong(
                f -> app.getSearchService().getAdultPrice(f, criteria.cabin()));
        if (direction == 1) flights.sort(priceComparator.thenComparing(Flight::getDepartureTime));
        else if (direction == 2) flights.sort(priceComparator.reversed().thenComparing(Flight::getDepartureTime));
        else flights.sort(Comparator.comparing(Flight::getDepartureTime));
        return flights;
    }

    private void fill(DefaultListModel<Flight> model, List<Flight> flights) {
        refreshing = true;
        try {
            model.clear();
            flights.forEach(model::addElement);
        } finally {
            refreshing = false;
        }
    }

    private void updateTotal() {
        SearchResult result = session().getSearchResult();
        if (result == null) return;
        SearchCriteria criteria = result.criteria();
        Flight go = outboundList.getSelectedValue();
        Flight back = criteria.isRoundTrip() ? inboundList.getSelectedValue() : null;
        selectionLabel.setVisible(go != null && criteria.isRoundTrip());
        if (go == null) {
            selectionLabel.setText("");
            totalLabel.setText("가는 편 항공권을 선택해 주세요.");
            totalGuide.setText("성인·소아·유아 인원별 요금이 자동 반영됩니다.");
            return;
        }
        if (criteria.isRoundTrip()) {
            String inbound = back == null ? "선택 대기" : flightSummary(back);
            selectionLabel.setText("가는 편 " + flightSummary(go) + "   |   오는 편 " + inbound);
        }
        long total = app.getSearchService().estimateTotal(go, back, criteria);
        if (criteria.isRoundTrip() && back == null) {
            totalLabel.setText("가는 편 예상 " + Formats.money(total) + " · 오는 편 선택 대기");
        } else {
            totalLabel.setText("선택한 항공권 예상 합계  " + Formats.money(total));
        }
        totalGuide.setText(criteria.describePassengers()
                + " · 세금 포함 · 좌석/수하물 추가요금 제외 (최종 결제 금액은 이후 확인)");
    }

    private static String flightSummary(Flight flight) {
        return flight.getFlightNumber() + " " + Formats.time(flight.getDepartureTime());
    }

    private void goNext() {
        Flight go = outboundList.getSelectedValue();
        if (go == null) {
            showWarning("항공권 선택", "가는 편 항공권을 선택하세요.");
            return;
        }
        Flight back = inboundList.getSelectedValue();
        if (session().getCriteria().isRoundTrip() && back == null) {
            showWarning("항공권 선택", "오는 편 항공권을 선택하세요.");
            return;
        }
        try {
            session().selectOutbound(go);
            if (session().getCriteria().isRoundTrip()) session().selectInbound(back);
            app.navigate(Screen.PASSENGER);
        } catch (AirlineException e) {
            showError(e);
        }
    }

    private static JComboBox<Object> bandBox() {
        JComboBox<Object> box = new JComboBox<>();
        box.addItem("전체 시간대");
        for (TimeBand timeBand : TimeBand.values()) box.addItem(timeBand);
        return box;
    }

    private static JComboBox<String> sortBox() {
        return new JComboBox<>(new String[]{"출발 빠른순", "가격 낮은순", "가격 높은순"});
    }

    private static JPanel listPanel(String title, JList<Flight> list, JComboBox<Object> band,
                                    JComboBox<String> sort, JLabel count) {
        JPanel panel = UiTheme.card(new BorderLayout(0, 8));
        JLabel heading = UiTheme.heading(title);
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        toolbar.setOpaque(false);
        toolbar.add(band);
        toolbar.add(sort);
        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.setOpaque(false);
        top.add(heading, BorderLayout.NORTH);
        top.add(toolbar, BorderLayout.CENTER);
        top.add(count, BorderLayout.SOUTH);
        panel.add(top, BorderLayout.NORTH);
        JScrollPane scroll = UiTheme.scroll(list);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    /** Swing JList의 각 항공권을 독립 카드처럼 그리는 renderer. */
    private final class FlightCardRenderer extends JPanel implements ListCellRenderer<Flight> {
        private final JPanel card = new JPanel(new BorderLayout(12, 0));
        private final JLabel headline = UiTheme.muted("");
        private final JLabel route = UiTheme.heading("");
        private final JLabel detail = UiTheme.muted("");
        private final JLabel price = UiTheme.heading("");
        private final JLabel seatsLabel = UiTheme.muted("");

        FlightCardRenderer() {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
            JPanel details = new JPanel(new GridLayout(3, 1, 0, 2));
            details.setOpaque(false);
            route.setFont(UiTheme.font(Font.BOLD, 19));
            details.add(headline);
            details.add(route);
            details.add(detail);

            JPanel fare = new JPanel(new GridLayout(3, 1, 0, 2));
            fare.setOpaque(false);
            JLabel perAdult = UiTheme.muted("성인 1인");
            for (JLabel label : List.of(perAdult, price, seatsLabel)) {
                label.setHorizontalAlignment(SwingConstants.RIGHT);
                fare.add(label);
            }
            card.add(details, BorderLayout.CENTER);
            card.add(fare, BorderLayout.EAST);
            add(card, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Flight> list, Flight flight,
                                                       int index, boolean selected, boolean focus) {
            if (flight == null) return this;
            SearchCriteria criteria = session().getCriteria();
            int seats = flight.countAvailableSeats(criteria.cabin());
            headline.setText(flight.getFlightNumber() + " · " + flight.getAircraft()
                    + (selected ? " · 선택됨" : ""));
            route.setText(Formats.time(flight.getDepartureTime()) + "  →  " + Formats.time(flight.getArrivalTime()));
            detail.setText(flight.getOrigin().getCode() + " → " + flight.getDestination().getCode()
                    + " · " + Formats.duration(flight.getFlightTime()));
            seatsLabel.setText((seats <= 5 ? "매진 임박 · " : "잔여 ") + seats + "석");
            price.setText(Formats.money(app.getSearchService().getAdultPrice(flight, criteria.cabin())));
            card.setBackground(selected ? UiTheme.PRIMARY_LIGHT : UiTheme.CARD);
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(selected || focus ? UiTheme.PRIMARY : UiTheme.BORDER),
                    BorderFactory.createEmptyBorder(12, 12, 12, 12)));
            headline.setForeground(selected ? UiTheme.PRIMARY_DARK : UiTheme.MUTED);
            seatsLabel.setForeground(seats <= 5 ? UiTheme.WARNING : UiTheme.MUTED);
            price.setForeground(selected ? UiTheme.PRIMARY_DARK : UiTheme.PRIMARY);
            return this;
        }
    }
}
