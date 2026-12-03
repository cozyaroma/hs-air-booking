package airline.ui.page.search;

import airline.domain.flight.Flight;
import airline.service.SearchCriteria;
import airline.ui.UiTheme;
import airline.util.Formats;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** 모든 목적지의 가는 편을 비교한 뒤, 선택한 노선의 항공권 선택 화면으로 이어진다. */
final class DestinationResultsDialog {
    private DestinationResultsDialog() { }

    static Optional<DestinationSearch.Offer> show(Component parent, List<DestinationSearch.Offer> offers) {
        SearchCriteria criteria = offers.get(0).result().criteria();
        String fareHeading = criteria.isRoundTrip() ? "왕복 예상 최저" : "편도 예상 합계";
        // 표의 각 행은 정렬된 검색 결과와 같은 순서다.
        DefaultTableModel model = new DefaultTableModel(
                new String[]{"목적지", "편명", "가는 편 출발", "가는 편 도착", fareHeading}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (DestinationSearch.Offer offer : offers) {
            Flight flight = offer.outbound();
            model.addRow(new Object[]{flight.getDestination(), flight.getFlightNumber(),
                    dateTime(flight.getDepartureTime()), dateTime(flight.getArrivalTime()),
                    Formats.money(offer.estimatedTotal())});
        }

        JTable table = new JTable(model);
        UiTheme.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSelectionInterval(0, 0);
        table.getColumnModel().getColumn(0).setPreferredWidth(180);
        table.getColumnModel().getColumn(1).setPreferredWidth(55);
        table.getColumnModel().getColumn(2).setPreferredWidth(130);
        table.getColumnModel().getColumn(3).setPreferredWidth(130);
        table.getColumnModel().getColumn(4).setPreferredWidth(120);
        table.setPreferredScrollableViewportSize(new Dimension(690, 220));

        JLabel guide = UiTheme.muted(criteria.origin().getCityName() + " 출발 · "
                + criteria.describePassengers() + " · " + criteria.cabin().getDisplayName()
                + " · 예상 요금은 세금 포함");
        JScrollPane scroll = new JScrollPane(table);
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.add(guide, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);

        int choice = JOptionPane.showOptionDialog(parent, panel, "모든 목적지 검색 결과",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null,
                new String[]{"선택한 항공권 보기", "검색 조건 다시 선택"}, "선택한 항공권 보기");
        int row = table.getSelectedRow();
        return choice == 0 && row >= 0 ? Optional.of(offers.get(row)) : Optional.empty();
    }

    private static String dateTime(LocalDateTime time) {
        return Formats.shortDate(time.toLocalDate()) + " " + Formats.time(time);
    }
}
