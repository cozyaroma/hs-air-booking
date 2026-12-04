package airline.ui.page.passenger;

import airline.domain.booking.Itinerary;
import airline.domain.passenger.AgeCalculator;
import airline.domain.passenger.Gender;
import airline.domain.passenger.Passenger;
import airline.domain.passenger.PassengerFactory;
import airline.domain.passenger.PassengerType;
import airline.exception.AirlineException;
import airline.service.SearchCriteria;
import airline.ui.AppContext;
import airline.ui.BasePanel;
import airline.ui.Screen;
import airline.ui.UiTheme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * [B 담당] 3단계: 승객 정보 입력 페이지.
 */
public class PassengerPage extends BasePanel {

    private final JPanel formList = new JPanel();
    private final List<PassengerRow> rows = new ArrayList<>();
    private SearchCriteria builtFor;

    public PassengerPage(AppContext app) {
        super(app, Screen.PASSENGER);
        formList.setLayout(new BoxLayout(formList, BoxLayout.Y_AXIS));
        formList.setOpaque(false);
        setScrollableContent(formList);

        addBackButton();
        JButton next = UiTheme.primaryButton("다음: 좌석 선택");
        next.addActionListener(e -> goNext());
        addFooterButton(next);
    }

    @Override
    protected void onShow() {
        SearchCriteria criteria = session().getCriteria();
        Itinerary itinerary = session().requireItinerary();
        if (criteria != builtFor) {
            buildRows(criteria, itinerary.requiresPassport());
            builtFor = criteria;
        }
        List<Passenger> saved = session().getPassengers();
        for (int i = 0; i < saved.size() && i < rows.size(); i++) {
            rows.get(i).fill(saved.get(i));
        }
    }

    private void buildRows(SearchCriteria criteria, boolean needsPassport) {
        formList.removeAll();
        rows.clear();
        List<PassengerType> types = criteria.toPassengerTypes();
        for (int i = 0; i < types.size(); i++) {
            PassengerRow row = new PassengerRow(i + 1, types.get(i), needsPassport);
            rows.add(row);
            formList.add(row.panel);
            formList.add(Box.createVerticalStrut(10));
        }
        formList.revalidate();
        formList.repaint();
    }

    private void goNext() {
        Itinerary itinerary = session().requireItinerary();
        try {
            List<Passenger> passengers = new ArrayList<>();
            for (PassengerRow row : rows) {
                passengers.add(row.toPassenger());
            }
            // 검증 규칙은 도메인 서비스(BookingService)에 위임
            app.getBookingService().validatePassengers(itinerary, passengers);
            session().setPassengers(passengers);
            app.navigate(Screen.SEAT);
        } catch (AirlineException e) {
            showError(e);
        }
    }

    /** 승객 1명의 입력 카드 */
    private static final class PassengerRow {

        private final PassengerType type;
        private final boolean needsPassport;
        private final JPanel panel;
        private final JTextField lastName = new JTextField(8);
        private final JTextField firstName = new JTextField(10);
        private final JComboBox<Gender> gender = new JComboBox<>(Gender.values());
        private final JTextField birth = new JTextField(8);
        private final JTextField passport = new JTextField(9);

        PassengerRow(int number, PassengerType type, boolean needsPassport) {
            this.type = type;
            this.needsPassport = needsPassport;
            gender.setSelectedIndex(-1);

            panel = UiTheme.card(new FlowLayout(FlowLayout.LEFT, 10, 4));
            panel.setAlignmentX(Component.LEFT_ALIGNMENT);
            panel.add(UiTheme.heading("승객 " + number + " (" + type.getDisplayName() + ")"));
            panel.add(field("영문 성", lastName));
            panel.add(field("영문 이름", firstName));
            panel.add(field("성별", gender));
            panel.add(field("생년월일 8자리", birth));
            if (needsPassport) {
                panel.add(field("여권번호", passport));
            }
        }

        Passenger toPassenger() throws AirlineException {
            return PassengerFactory.create(
                    type,
                    lastName.getText().trim().toUpperCase(),
                    firstName.getText().trim().toUpperCase(),
                    (Gender) gender.getSelectedItem(),
                    AgeCalculator.parseBirthDate(birth.getText()),
                    passport.getText().trim().toUpperCase()
            );
        }

        void fill(Passenger p) {
            lastName.setText(p.getLastName());
            firstName.setText(p.getFirstName());
            gender.setSelectedItem(p.getGender());
            birth.setText(p.getBirthDate().toString().replace("-", ""));
            if (needsPassport) {
                passport.setText(p.getPassportNumber() == null ? "" : p.getPassportNumber());
            }
        }

        private static JComponent field(String label, JComponent input) {
            JPanel box = new JPanel();
            box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
            box.setOpaque(false);
            JLabel title = UiTheme.muted(label);
            title.setAlignmentX(Component.LEFT_ALIGNMENT);
            input.setAlignmentX(Component.LEFT_ALIGNMENT);
            box.add(title);
            box.add(input);
            return box;
        }
    }
}