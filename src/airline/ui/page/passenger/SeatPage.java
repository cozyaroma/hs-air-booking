package airline.ui.page.passenger;

import airline.domain.booking.Itinerary;
import airline.domain.booking.SegmentType;
import airline.domain.flight.AircraftType;
import airline.domain.flight.Flight;
import airline.domain.passenger.Passenger;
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
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * [B 담당] 4단계: 좌석 선택 페이지.
 */
public class SeatPage extends BasePanel {

    private final JPanel container = new JPanel(new BorderLayout(0, 12));
    private final JTabbedPane segmentTabs = new JTabbedPane();
    private final JPanel summaryCard = UiTheme.card(new BorderLayout(0, 6));
    private final JPanel summaryBody = new JPanel();

    private final Map<SegmentType, Passenger> activePassengerBySegment = new EnumMap<>(SegmentType.class);
    private final Map<SegmentType, SegmentView> segmentViews = new EnumMap<>(SegmentType.class);

    public SeatPage(AppContext app) {
        super(app, Screen.SEAT);
        container.setOpaque(false);
        segmentTabs.setFont(UiTheme.font(Font.BOLD, 14));
        container.add(segmentTabs, BorderLayout.CENTER);

        summaryBody.setLayout(new BoxLayout(summaryBody, BoxLayout.Y_AXIS));
        summaryBody.setOpaque(false);
        summaryCard.add(UiTheme.heading("승객별 좌석 및 추가 요금 요약"), BorderLayout.NORTH);
        summaryCard.add(summaryBody, BorderLayout.CENTER);
        container.add(summaryCard, BorderLayout.SOUTH);

        setScrollableContent(container);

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
        List<Passenger> seatedPassengers = session().getSeatedPassengers();

        int prevTab = segmentTabs.getSelectedIndex();
        segmentTabs.removeAll();
        segmentViews.clear();

        for (SegmentType segment : itinerary.getSegments()) {
            Passenger current = activePassengerBySegment.get(segment);
            if (current == null || !seatedPassengers.contains(current)) {
                current = seatedPassengers.isEmpty() ? null : seatedPassengers.get(0);
                activePassengerBySegment.put(segment, current);
            }
            SegmentView view = new SegmentView(segment, itinerary.getFlight(segment));
            segmentViews.put(segment, view);
            String tabTitle = segment.getDisplayName() + " (" + itinerary.getFlight(segment).getFlightNumber() + ")";
            segmentTabs.addTab(tabTitle, view.root);
        }

        if (prevTab >= 0 && prevTab < segmentTabs.getTabCount()) {
            segmentTabs.setSelectedIndex(prevTab);
        }
        refreshAllViews();
    }

    private void refreshAllViews() {
        for (SegmentView view : segmentViews.values()) {
            view.refresh();
        }
        refreshSummary();
    }

    private void refreshSummary() {
        Itinerary itinerary = session().requireItinerary();
        summaryBody.removeAll();

        long totalExtraFee = 0;
        for (Passenger p : session().getSeatedPassengers()) {
            List<String> parts = new ArrayList<>();
            for (SegmentType seg : itinerary.getSegments()) {
                Seat seat = session().getSeat(seg, p);
                if (seat == null) {
                    parts.add(seg.getDisplayName() + " 미선택");
                } else {
                    String feeText = seat.getExtraFee() > 0 ? "(+" + Formats.money(seat.getExtraFee()) + ")" : "";
                    parts.add(seg.getDisplayName() + " " + seat.getCode() + feeText);
                    totalExtraFee += seat.getExtraFee();
                }
            }
            JLabel line = new JLabel("• " + p.getFullName() + " : " + String.join("  |  ", parts));
            line.setFont(UiTheme.font(Font.PLAIN, 13));
            line.setForeground(UiTheme.TEXT);
            summaryBody.add(line);
            summaryBody.add(Box.createVerticalStrut(3));
        }

        if (totalExtraFee > 0) {
            JLabel feeLabel = new JLabel("좌석 선택 추가 요금 합계: +" + Formats.money(totalExtraFee));
            feeLabel.setFont(UiTheme.font(Font.BOLD, 13));
            feeLabel.setForeground(UiTheme.WARNING);
            summaryBody.add(Box.createVerticalStrut(4));
            summaryBody.add(feeLabel);
        }

        summaryBody.revalidate();
        summaryBody.repaint();
    }

    private void handleSeatClick(SegmentType segment, Flight flight, Seat seat) {
        Itinerary itinerary = session().requireItinerary();
        Passenger active = activePassengerBySegment.get(segment);
        if (active == null) {
            return;
        }

        // 1. 이미 내가(또는 같은 구간의 승객이) 선택한 좌석을 다시 클릭하면 해제
        Passenger occupant = session().findPassengerAt(segment, seat).orElse(null);
        if (occupant != null) {
            if (occupant.equals(active)) {
                session().unassignSeat(segment, active);
                refreshAllViews();
            } else {
                showWarning("좌석 중복", occupant.getFullName() + " 승객이 이미 선택한 좌석입니다.");
            }
            return;
        }

        // 2. 좌석 규칙 검사 후 배정
        try {
            app.getBookingService().checkSeat(flight, itinerary.getCabin(), active, seat);
            session().assignSeat(segment, active, seat);

            // 배정 후 아직 좌석이 없는 다음 승객으로 자동 포커스 이동
            for (Passenger p : session().getSeatedPassengers()) {
                if (session().getSeat(segment, p) == null) {
                    activePassengerBySegment.put(segment, p);
                    break;
                }
            }
            refreshAllViews();
        } catch (AirlineException e) {
            showError(e);
        }
    }

    private void autoAssign(SegmentType segment) {
        Itinerary itinerary = session().requireItinerary();
        try {
            Map<Passenger, Seat> seats = app.getBookingService().autoAssignSeats(
                    itinerary.getFlight(segment),
                    itinerary.getCabin(),
                    session().getSeatedPassengers(),
                    session().getSeats(segment)
            );
            session().replaceSeats(segment, seats);
        } catch (AirlineException e) {
            showError(e);
        }
    }

    private void autoAssignAll() {
        for (SegmentType segment : session().requireItinerary().getSegments()) {
            autoAssign(segment);
        }
        refreshAllViews();
    }

    private void goNext() {
        if (!session().allSeatsAssigned()) {
            Itinerary itinerary = session().requireItinerary();
            List<String> missing = new ArrayList<>();
            for (SegmentType seg : itinerary.getSegments()) {
                for (Passenger p : session().getSeatedPassengers()) {
                    if (session().getSeat(seg, p) == null) {
                        missing.add(seg.getDisplayName() + " - " + p.getFullName());
                    }
                }
            }
            showWarning("좌석 선택 미완료", "다음 승객의 좌석을 먼저 선택해 주세요:\n• " + String.join("\n• ", missing));
            return;
        }
        app.navigate(Screen.PAYMENT);
    }

    /** 구간 하나(가는 편 또는 오는 편)의 좌석 선택 UI */
    private final class SegmentView {

        private final SegmentType segment;
        private final Flight flight;
        private final JPanel root;
        private final JPanel passengerListPanel = new JPanel();
        private final Map<String, SeatButton> seatButtons = new HashMap<>();

        SegmentView(SegmentType segment, Flight flight) {
            this.segment = segment;
            this.flight = flight;

            root = UiTheme.card(new BorderLayout(16, 12));

            // 상단 항공편 정보 + 자동 배정 버튼
            JPanel topBar = new JPanel(new BorderLayout());
            topBar.setOpaque(false);

            JPanel info = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            info.setOpaque(false);
            info.add(UiTheme.heading(segment.getDisplayName() + " · " + flight.getFlightNumber()));
            info.add(UiTheme.muted(Formats.dateTime(flight.getDepartureTime())
                    + " | " + flight.getAircraft().getDisplayName()
                    + " | 선택 등급: " + session().requireItinerary().getCabin().getDisplayName()));
            topBar.add(info, BorderLayout.WEST);

            JButton autoBtn = UiTheme.secondaryButton("이 구간 자동 배정");
            autoBtn.addActionListener(e -> {
                autoAssign(segment);
                refreshAllViews();
            });
            topBar.add(autoBtn, BorderLayout.EAST);
            root.add(topBar, BorderLayout.NORTH);

            // 왼쪽: 승객 선택 목록
            JPanel leftPanel = UiTheme.card(new BorderLayout(0, 8));
            leftPanel.setPreferredSize(new Dimension(250, 320));
            leftPanel.add(UiTheme.heading("승객 선택"), BorderLayout.NORTH);

            passengerListPanel.setLayout(new BoxLayout(passengerListPanel, BoxLayout.Y_AXIS));
            passengerListPanel.setOpaque(false);
            leftPanel.add(passengerListPanel, BorderLayout.CENTER);

            JLabel tip = UiTheme.muted(UiTheme.html("승객을 클릭한 뒤 오른쪽 좌석을 누르세요.\n같은 좌석을 다시 누르면 해제됩니다."));
            leftPanel.add(tip, BorderLayout.SOUTH);
            root.add(leftPanel, BorderLayout.WEST);

            // 오른쪽: 범례 + 항공기 좌석 배치도
            JPanel rightPanel = new JPanel(new BorderLayout(0, 10));
            rightPanel.setOpaque(false);
            rightPanel.add(createLegend(), BorderLayout.NORTH);
            rightPanel.add(createSeatMap(), BorderLayout.CENTER);
            root.add(rightPanel, BorderLayout.CENTER);
        }

        private JPanel createLegend() {
            JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
            legend.setOpaque(false);
            legend.add(legendChip("선택 가능", Color.WHITE, UiTheme.BORDER, UiTheme.TEXT));
            legend.add(legendChip("내가 선택", UiTheme.PRIMARY, UiTheme.PRIMARY, Color.WHITE));
            legend.add(legendChip("비상구(유료)", UiTheme.SEAT_EXIT, UiTheme.WARNING, UiTheme.TEXT));
            legend.add(legendChip("예약됨", UiTheme.SEAT_TAKEN, UiTheme.SEAT_TAKEN, UiTheme.MUTED));
            legend.add(legendChip("다른 등급", UiTheme.SEAT_OTHER_CABIN, UiTheme.BORDER, UiTheme.MUTED));
            return legend;
        }

        private JComponent legendChip(String text, Color bg, Color border, Color fg) {
            JLabel label = new JLabel(text);
            label.setFont(UiTheme.font(Font.BOLD, 12));
            label.setOpaque(true);
            label.setBackground(bg);
            label.setForeground(fg);
            label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(border),
                    BorderFactory.createEmptyBorder(3, 8, 3, 8)
            ));
            return label;
        }

        private JPanel createSeatMap() {
            JPanel grid = new JPanel(new GridBagLayout());
            grid.setBackground(UiTheme.CARD);
            grid.setBorder(UiTheme.cardBorder());

            Map<String, Seat> seatByCode = new HashMap<>();
            for (Seat s : flight.getSeats()) {
                seatByCode.put(s.getCode(), s);
            }

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(3, 3, 3, 3);

            // 열 헤더 (A B C  [통로]  D E F)
            gbc.gridy = 0;
            gbc.gridx = 0;
            grid.add(new JLabel(""), gbc);

            char[] cols = AircraftType.ALL_COLUMNS;
            for (int c = 0; c < cols.length; c++) {
                gbc.gridx = c < 3 ? c + 1 : c + 2; // 인덱스 4번 자리는 가운데 통로
                JLabel colLabel = new JLabel(String.valueOf(cols[c]), SwingConstants.CENTER);
                colLabel.setFont(UiTheme.font(Font.BOLD, 13));
                colLabel.setForeground(UiTheme.MUTED);
                grid.add(colLabel, gbc);
            }

            int totalRows = flight.getAircraft().getTotalRows();
            for (int row = 1; row <= totalRows; row++) {
                gbc.gridy = row;

                // 행 번호
                gbc.gridx = 0;
                JLabel rowLabel = new JLabel(String.valueOf(row), SwingConstants.RIGHT);
                rowLabel.setFont(UiTheme.font(Font.BOLD, 12));
                rowLabel.setForeground(UiTheme.MUTED);
                rowLabel.setPreferredSize(new Dimension(26, 30));
                grid.add(rowLabel, gbc);

                // 가운데 통로 여백
                gbc.gridx = 4;
                grid.add(Box.createHorizontalStrut(20), gbc);

                for (int c = 0; c < cols.length; c++) {
                    gbc.gridx = c < 3 ? c + 1 : c + 2;
                    String code = row + String.valueOf(cols[c]);
                    Seat seat = seatByCode.get(code);
                    if (seat != null) {
                        SeatButton btn = new SeatButton(seat);
                        btn.addActionListener(e -> handleSeatClick(segment, flight, seat));
                        seatButtons.put(code, btn);
                        grid.add(btn, gbc);
                    } else {
                        // 비즈니스석 2-2 구조에서 B, E 열은 빈 공간
                        grid.add(Box.createHorizontalStrut(46), gbc);
                    }
                }
            }
            return grid;
        }

        void refresh() {
            // 1. 승객 목록 갱신
            passengerListPanel.removeAll();
            Passenger active = activePassengerBySegment.get(segment);

            for (Passenger p : session().getSeatedPassengers()) {
                boolean isSelected = p.equals(active);
                Seat assigned = session().getSeat(segment, p);

                String prefix = isSelected ? "▶ " : "   ";
                String seatText = assigned == null ? "미선택" : assigned.getCode();
                JButton pBtn = new JButton(prefix + p.getFullName() + "  [" + seatText + "]");
                pBtn.setHorizontalAlignment(SwingConstants.LEFT);
                pBtn.setFont(UiTheme.font(isSelected ? Font.BOLD : Font.PLAIN, 13));
                pBtn.setFocusPainted(false);
                pBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                pBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

                if (isSelected) {
                    pBtn.setBackground(UiTheme.PRIMARY_LIGHT);
                    pBtn.setForeground(UiTheme.PRIMARY);
                    pBtn.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(UiTheme.PRIMARY, 2),
                            BorderFactory.createEmptyBorder(6, 10, 6, 10)
                    ));
                } else {
                    pBtn.setBackground(Color.WHITE);
                    pBtn.setForeground(UiTheme.TEXT);
                    pBtn.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(UiTheme.BORDER),
                            BorderFactory.createEmptyBorder(6, 10, 6, 10)
                    ));
                }

                pBtn.addActionListener(e -> {
                    activePassengerBySegment.put(segment, p);
                    refresh();
                });

                passengerListPanel.add(pBtn);
                passengerListPanel.add(Box.createVerticalStrut(6));
            }
            passengerListPanel.revalidate();
            passengerListPanel.repaint();

            // 2. 좌석 버튼 상태 갱신
            var targetCabin = session().requireItinerary().getCabin();
            for (SeatButton btn : seatButtons.values()) {
                Passenger occupant = session().findPassengerAt(segment, btn.seat).orElse(null);
                btn.updateAppearance(targetCabin, occupant, occupant != null && occupant.equals(active));
            }
        }
    }

    /** 좌석 객체를 캡슐화하여 스스로 색상과 텍스트를 결정하는 버튼 */
    private static final class SeatButton extends JButton {

        private final Seat seat;

        SeatButton(Seat seat) {
            this.seat = seat;
            setPreferredSize(new Dimension(48, 32));
            setFont(UiTheme.font(Font.BOLD, 11));
            setFocusPainted(false);
            setOpaque(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        void updateAppearance(airline.domain.seat.CabinClass targetCabin, Passenger occupant, boolean isCurrentPassenger) {
            String tip = seat.getCode() + " (" + seat.getDescription() + ")";
            if (seat.getExtraFee() > 0) {
                tip += " +" + Formats.money(seat.getExtraFee());
            }

            if (!seat.isAvailable()) {
                setText("■");
                setBackground(UiTheme.SEAT_TAKEN);
                setForeground(UiTheme.MUTED);
                setBorder(BorderFactory.createLineBorder(UiTheme.SEAT_TAKEN));
                setToolTipText(tip + " - 이미 예약됨");
            } else if (seat.getCabin() != targetCabin) {
                setText(seat.getCode());
                setBackground(UiTheme.SEAT_OTHER_CABIN);
                setForeground(UiTheme.MUTED);
                setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
                setToolTipText(tip + " - 다른 좌석 등급 (선택 불가)");
            } else if (occupant != null) {
                setText(seat.getCode());
                setBackground(isCurrentPassenger ? UiTheme.PRIMARY : UiTheme.PRIMARY_DARK);
                setForeground(Color.WHITE);
                setBorder(BorderFactory.createLineBorder(UiTheme.PRIMARY_DARK));
                setToolTipText(tip + " - 선택됨: " + occupant.getFullName());
            } else if (seat instanceof ExitRowSeat) {
                setText(seat.getCode());
                setBackground(UiTheme.SEAT_EXIT);
                setForeground(UiTheme.WARNING);
                setBorder(BorderFactory.createLineBorder(UiTheme.WARNING));
                setToolTipText(tip + " - 비상구석 (만 15세 이상 / 유아 동반 불가)");
            } else {
                setText(seat.getCode());
                setBackground(Color.WHITE);
                setForeground(UiTheme.TEXT);
                setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
                setToolTipText(tip);
            }
        }
    }
}
