package airline.ui.page.search;

import airline.ui.UiTheme;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import java.awt.Component;

/** 검색과 선택 화면에서 같은 요금 안내를 보여 준다. */
final class FareGuide {
    private static final String TITLE = "요금 안내";
    private static final String MESSAGE = """
            승객별 운임
            • 성인: 기본 운임 100% + 세금·유류할증료
            • 소아: 성인 기본 운임의 75% + 세금·유류할증료
            • 유아: 국내선 무료, 국제선은 성인 기본 운임의 10% (세금·유류할증료 면제)

            유아는 별도 좌석 없이 보호자와 탑승하며, 성인 1명당 유아 1명까지 동반할 수 있습니다.

            임박 예약 할증 (성인 1인·구간 기준)
            • 출발 7일 이내 +20,000원, 72시간 이내 +50,000원, 24시간 이내 +100,000원
            • 해당하는 할증 중 가장 큰 금액만 적용하고, 소아·유아 운임 비율을 반영합니다.

            화면에 표시되는 금액
            • 달력과 항공권 카드: 세금·유류할증료를 포함한 성인 1인 요금
            • 예상 합계: 선택한 구간과 성인·소아·유아 인원을 반영한 금액
            • 유료 좌석과 추가 수하물 요금은 결제 단계에서 별도로 확인합니다.
            """;

    private FareGuide() { }

    static JButton button(Component parent) {
        JButton button = UiTheme.secondaryButton(TITLE);
        button.addActionListener(e ->
                JOptionPane.showMessageDialog(parent, MESSAGE.strip(), TITLE, JOptionPane.INFORMATION_MESSAGE));
        return button;
    }
}
