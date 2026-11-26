package airline.ui.page.search;

import airline.domain.flight.Airport;
import airline.domain.passenger.AgeCalculator;
import airline.exception.AirlineException;
import airline.ui.UiTheme;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;

/** 탑승일 기준 만 나이를 계산하는 A파트 독립 입력 창. */
public final class AgeCalculatorDialog {
    private AgeCalculatorDialog() { }

    public static void show(JPanel parent, LocalDate departure, Airport origin, Airport destination) {
        if (departure == null) {
            JOptionPane.showMessageDialog(parent, "가는 날을 먼저 선택해 주세요.",
                    "만 나이 계산기", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JTextField birthInput = new JTextField(12);
        JLabel description = UiTheme.muted("생년월일을 8자리로 입력하세요. 예: 20141113");
        JPanel input = new JPanel(new GridLayout(0, 1, 6, 6));
        input.add(new JLabel("탑승일: " + departure));
        input.add(description);
        input.add(birthInput);

        int choice = JOptionPane.showConfirmDialog(parent, input, "만 나이 계산기",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) return;

        try {
            AgeCalculator.AgeResult result = AgeCalculator.calculate(birthInput.getText(), departure);
            String routeDescription = "";
            if (origin != null && destination != null) {
                boolean domestic = origin.isInKorea() && destination.isInKorea();
                routeDescription = "\n현재 노선 기준: " + (domestic ? "국내선 " : "국제선 ")
                        + result.typeFor(domestic).getDisplayName();
            }
            String message = result.describe() + routeDescription
                    + "\n※ 실제 예매 시에는 승객별 생년월일을 별도로 확인합니다.";
            JOptionPane.showMessageDialog(parent, message, "만 나이 계산 결과",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (AirlineException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(parent, ex.getMessage(), "생년월일 입력 오류",
                    JOptionPane.WARNING_MESSAGE);
        }
    }
}
