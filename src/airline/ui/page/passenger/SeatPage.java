package airline.ui.page.passenger;

import airline.domain.booking.Itinerary;
import airline.domain.booking.SegmentType;
import airline.domain.flight.AircraftType;
import airline.domain.flight.Flight;
import airline.domain.passenger.Passenger;
import airline.domain.seat.CabinClass;
import airline.domain.seat.ExitRowSeat;
import airline.domain.seat.Seat;
import airline.exception.AirlineException;
import airline.ui.AppContext;
import airline.ui.BasePanel;
import airline.ui.Screen;
import airline.ui.UiTheme;
import airline.util.Formats;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * [B 담당] 4단계: 좌석 선택 페이지.
 */
public class SeatPage extends BasePanel {

    private final JTabbedPane tabs = new JTabbedPane();
    private final Map<SegmentType, Passenger> selectedPassenger = new EnumMap<>(SegmentType.class);
    private final Map<SegmentType, SegmentPanel> segmentPanels = new EnumMap<>(SegmentType.class);

    public SeatPage(AppContext app) {
        super(app, Screen.SEAT);
        tabs.setFont(UiTheme.font(Font.BOLD, 14));
        setScrollableContent(tabs);

        addBackButton();
        JButton autoAll = UiTheme.secondaryButton("모든 구간 자동 배정");
        autoAll.addActionListener(e -> autoAssignAll());
        addFooterButton(autoAll);

        JButton next = UiTheme.primaryButton("다음: 결제");
        next.addActionListener(e -> goNext());
        addFooterButton(next);
    }

    @Override
    protected void onShow() {
        Itinerary itinerary = session().requireItinerary();
        List<Passenger> passengers = session().getSeatedPassengers();

        int prevTab = tabs.getSelectedIndex();
        tabs.removeAll();
        segmentPanels.clear();

        for (SegmentType seg : itinerary.getSegments()) {
            Passenger current = selectedPassenger.get(seg);
            if (current == null || !passengers.contains(current)) {
                selectedPassenger.put(seg, passengers.isEmpty() ? null : passengers.get(0));
            }
            SegmentPanel panel = new SegmentPanel(seg, itinerary.getFlight(seg));
            segmentPanels.put(seg, panel);
            tabs.addTab(seg.getDisplayName() + " (" + itinerary.getFlight(seg).getFlightNumber() + ")", panel);
        }
        if (prevTab >= 0 && prevTab < tabs.getTabCount()) {
            tabs.setSelectedIndex(prevTab);
        }
        refreshAll();
    }

    private void refreshAll() {
        for (SegmentPanel panel : segmentPanels.values()) {
            panel.refresh();
        }
    }

    private void onSeatClicked(SegmentType seg, Flight flight, Seat seat) {
        Passenger active = selectedPassenger.get(seg);
        if (active == null) {
            return;
        }
        // 이미 선택된 좌석 처리 (본인이면 해제, 타인이면 중복 안내)
        Passenger occupant = session().findPassengerAt(seg, seat).orElse(null);
        if (occupant != null) {
            if (occupant.equals(active)) {
                session().unassignSeat(seg, active);
                refreshAll();
            } else {
                showWarning("좌석 중복", occupant.getFullName() + " 승객이 이미 선택한 좌석입니다.");
            }
            return;
        }
        // 제한 좌석·등급 규칙은 도메인 서비스(BookingService)에 위임
        try {
            app.getBookingService().checkSeat(flight, session().requireItinerary().getCabin(), active, seat);
            session().assignSeat(seg, active, seat);
            refreshAll();
        } catch (AirlineException e) {
            showError(e);
        }
    }

    private void autoAssign(SegmentType seg) {
        Itinerary it = session().requireItinerary();
        try {
            Map<Passenger, Seat> seats = app.getBookingService().autoAssignSeats(
                    it.getFlight(seg), it.getCabin(), session().getSeatedPassengers(), session().getSeats(seg));
            session().replaceSeats(seg, seats);
            refreshAll();
        } catch (AirlineException e) {
            showError(e);
        }
    }

    private void autoAssignAll() {
        for (SegmentType seg : session().requireItinerary().getSegments()) {
            autoAssign(seg);
        }
    }

    private void goNext() {
        if (!session().allSeatsAssigned()) {
            showWarning("좌석 선택 미완료", "모든 구간에서 좌석 배정 대상 승객 전원의 좌석을 선택하세요.");
            return;
        }
        app.navigate(Screen.PAYMENT);
    }

    /** 구간별(가는 편 / 오는 편) 좌석 선택 화면 */
    private final class SegmentPanel extends JPanel {

        private final SegmentType seg;
        private final Flight flight;
        private final JPanel passengerBox = new JPanel();
        private final Map<String, SeatButton> buttons = new HashMap<>();

        SegmentPanel(SegmentType seg, Flight flight) {
            super(new BorderLayout(16, 12));
            this.seg = seg;
            this.flight = flight;
            setBackground(UiTheme.CARD);
            setBorder(UiTheme.cardBorder());

            // 상단: 항공편 정보 + 자동 배정
            JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            top.setOpaque(false);
            top.add(UiTheme.heading(seg.getDisplayName() + " · " + flight.getFlightNumber()));
            top.add(UiTheme.muted(Formats.dateTime(flight.getDepartureTime()) + " | " + flight.getAircraft()));
            JButton autoBtn = UiTheme.secondaryButton("이 구간 자동 배정");
            autoBtn.addActionListener(e -> autoAssign(seg));
            top.add(autoBtn);
            add(top, BorderLayout.NORTH);

            // 왼쪽: 승객 목록
            JPanel left = UiTheme.card(new BorderLayout(0, 8));
            left.setPreferredSize(new Dimension(230, 300));
            left.add(UiTheme.heading("좌석 배정 대상 승객"), BorderLayout.NORTH);
            passengerBox.setLayout(new BoxLayout(passengerBox, BoxLayout.Y_AXIS));
            passengerBox.setOpaque(false);
            left.add(passengerBox, BorderLayout.CENTER);
            add(left, BorderLayout.WEST);

            // 오른쪽: 범례 + 좌석 배치도
            JPanel right = new JPanel(new BorderLayout(0, 8));
            right.setOpaque(false);
            right.add(createLegend(), BorderLayout.NORTH);
            right.add(createGrid(), BorderLayout.CENTER);
            add(right, BorderLayout.CENTER);
        }

        private JPanel createLegend() {
            JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            p.setOpaque(false);
            p.add(UiTheme.tag("선택 가능", Color.WHITE, UiTheme.TEXT));
            p.add(UiTheme.tag("내 선택", UiTheme.PRIMARY, Color.WHITE));
            p.add(UiTheme.tag("비상구(유료)", UiTheme.SEAT_EXIT, UiTheme.WARNING));
            p.add(UiTheme.tag("예약됨", UiTheme.SEAT_TAKEN, UiTheme.MUTED));
            p.add(UiTheme.tag("다른 등급", UiTheme.SEAT_OTHER_CABIN, UiTheme.MUTED));
            return p;
        }

        private JPanel createGrid() {
            JPanel grid = new JPanel(new GridBagLayout());
            grid.setOpaque(false);

            Map<String, Seat> seatMap = new HashMap<>();
            for (Seat s : flight.getSeats()) {
                seatMap.put(s.getCode(), s);
            }

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(3, 3, 3, 3);
            char[] cols = AircraftType.ALL_COLUMNS;

            // 열 머리글 (A B C  [통로]  D E F)
            gbc.gridy = 0;
            for (int c = 0; c < cols.length; c++) {
                gbc.gridx = c < 3 ? c + 1 : c + 2;
                grid.add(new JLabel(String.valueOf(cols[c]), SwingConstants.CENTER), gbc);
            }

            for (int row = 1; row <= flight.getAircraft().getTotalRows(); row++) {
                gbc.gridy = row;
                gbc.gridx = 0;
                grid.add(UiTheme.muted(String.valueOf(row)), gbc);
                gbc.gridx = 4;
                grid.add(Box.createHorizontalStrut(18), gbc);

                for (int c = 0; c < cols.length; c++) {
                    gbc.gridx = c < 3 ? c + 1 : c + 2;
                    String code = row + String.valueOf(cols[c]);
                    Seat seat = seatMap.get(code);
                    if (seat != null) {
                        SeatButton btn = new SeatButton(seat);
                        btn.addActionListener(e -> onSeatClicked(seg, flight, seat));
                        buttons.put(code, btn);
                        grid.add(btn, gbc);
                    }
                }
            }
            return grid;
        }

        void refresh() {
            passengerBox.removeAll();
            Passenger active = selectedPassenger.get(seg);
            for (Passenger p : session().getSeatedPassengers()) {
                boolean isSelected = p.equals(active);
                Seat seat = session().getSeat(seg, p);
                String label = (isSelected ? "▶ " : "   ") + p.getFullName() + " [" + (seat == null ? "미선택" : seat.getCode()) + "]";
                JButton btn = isSelected ? UiTheme.primaryButton(label) : UiTheme.secondaryButton(label);
                btn.setHorizontalAlignment(SwingConstants.LEFT);
                btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
                btn.addActionListener(e -> {
                    selectedPassenger.put(seg, p);
                    refresh();
                });
                passengerBox.add(btn);
                passengerBox.add(Box.createVerticalStrut(6));
            }
            passengerBox.revalidate();
            passengerBox.repaint();

            CabinClass targetCabin = session().requireItinerary().getCabin();
            for (SeatButton btn : buttons.values()) {
                Passenger occupant = session().findPassengerAt(seg, btn.seat).orElse(null);
                btn.update(targetCabin, occupant, occupant != null && occupant.equals(active));
            }
        }
    }

    /** 좌석 객체 상태를 색으로 표현하는 버튼 */
    private static final class SeatButton extends JButton {

        private final Seat seat;

        SeatButton(Seat seat) {
            super(seat.getCode());
            this.seat = seat;
            setPreferredSize(new Dimension(48, 30));
            setFont(UiTheme.font(Font.BOLD, 11));
            setFocusPainted(false);
            setOpaque(true);
        }

        void update(CabinClass targetCabin, Passenger occupant, boolean isMine) {
            if (!seat.isAvailable()) {
                setText("■");
                setBackground(UiTheme.SEAT_TAKEN);
                setForeground(UiTheme.MUTED);
            } else if (seat.getCabin() != targetCabin) {
                setText(seat.getCode());
                setBackground(UiTheme.SEAT_OTHER_CABIN);
                setForeground(UiTheme.MUTED);
            } else if (occupant != null) {
                setText(seat.getCode());
                setBackground(isMine ? UiTheme.PRIMARY : UiTheme.PRIMARY_DARK);
                setForeground(Color.WHITE);
            } else if (seat instanceof ExitRowSeat) {
                setText(seat.getCode());
                setBackground(UiTheme.SEAT_EXIT);
                setForeground(UiTheme.WARNING);
            } else {
                setText(seat.getCode());
                setBackground(Color.WHITE);
                setForeground(UiTheme.TEXT);
            }
            setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        }
    }
}