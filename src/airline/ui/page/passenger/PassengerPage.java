package airline.ui.page.passenger;

import airline.domain.booking.Itinerary;
import airline.domain.passenger.AgeCalculator;
import airline.domain.passenger.Gender;
import airline.domain.passenger.InfantPassenger;
import airline.domain.passenger.Passenger;
import airline.domain.passenger.PassengerFactory;
import airline.domain.passenger.PassengerType;
import airline.exception.AirlineException;
import airline.service.SearchCriteria;
import airline.ui.AppContext;
import airline.ui.BasePanel;
import airline.ui.Screen;
import airline.ui.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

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

        JButton demoBtn = UiTheme.secondaryButton("시연용 예시 입력");
        demoBtn.addActionListener(e -> fillDemoData());
        addFooterButton(demoBtn);

        JButton next = UiTheme.primaryButton("다음: 좌석 선택");
        next.addActionListener(e -> goNext());
        addFooterButton(next);
    }

    @Override
    protected void onShow() {
        SearchCriteria criteria = session().getCriteria();
        Itinerary itinerary = session().requireItinerary();
        LocalDate travelDate = itinerary.getOutbound().getDepartureDate();
        boolean isDomestic = !itinerary.requiresPassport();

        if (criteria != builtFor) {
            buildRows(criteria, itinerary.requiresPassport(), travelDate, isDomestic);
            builtFor = criteria;
        }

        List<Passenger> saved = session().getPassengers();
        for (int i = 0; i < saved.size() && i < rows.size(); i++) {
            rows.get(i).fill(saved.get(i));
        }
    }

    private void buildRows(SearchCriteria criteria, boolean needsPassport, LocalDate travelDate, boolean isDomestic) {
        formList.removeAll();
        rows.clear();
        List<PassengerType> types = criteria.toPassengerTypes();
        for (int i = 0; i < types.size(); i++) {
            PassengerRow row = new PassengerRow(i + 1, types.get(i), needsPassport, travelDate, isDomestic);
            rows.add(row);
            formList.add(row.panel);
            formList.add(Box.createVerticalStrut(12));
        }
        formList.revalidate();
        formList.repaint();
    }

    private void fillDemoData() {
        Itinerary itinerary = session().requireItinerary();
        LocalDate base = itinerary.getOutbound().getDepartureDate();
        String[][] sampleNames = {
                {"HONG", "GILDONG"}, {"KIM", "YUNA"}, {"PARK", "MINJUN"},
                {"LEE", "SEOJUN"}, {"CHOI", "JIWOO"}, {"JUNG", "HAYOON"}
        };

        for (int i = 0; i < rows.size(); i++) {
            PassengerRow row = rows.get(i);
            String[] name = sampleNames[i % sampleNames.length];
            row.lastName.setText(name[0]);
            row.firstName.setText(name[1]);
            row.gender.setSelectedIndex(i % 2);

            LocalDate dob = switch (row.type) {
                case ADULT -> base.minusYears(30).minusDays(i * 15L);
                case CHILD -> base.minusYears(8).minusDays(i * 10L);
                case INFANT -> base.minusMonths(10).minusDays(i * 5L);
            };
            row.birth.setText(dob.toString().replace("-", ""));
            if (row.needsPassport) {
                row.passport.setText(String.format("M%08d", 12345670 + i));
            }
        }
    }

    private void goNext() {
        Itinerary itinerary = session().requireItinerary();
        for (PassengerRow row : rows) {
            row.resetHighlights();
        }
        try {
            List<Passenger> passengers = new ArrayList<>();
            for (PassengerRow row : rows) {
                passengers.add(row.toPassenger());
            }
            app.getBookingService().validatePassengers(itinerary, passengers);

            // 검증 통과 후 유아-보호자 연결 정보 표시 업데이트
            for (int i = 0; i < passengers.size(); i++) {
                if (passengers.get(i) instanceof InfantPassenger infant && infant.getGuardian() != null) {
                    rows.get(i).updateGuardianInfo(infant.getGuardian().getFullName());
                }
            }

            // 이전 단계에서 입력을 확인만 한 경우 기존 좌석·수하물 배정을 유지한다.
            if (!samePassengers(session().getPassengers(), passengers)) {
                session().setPassengers(passengers);
            }
            app.navigate(Screen.SEAT);
        } catch (AirlineException e) {
            highlightInvalidFields();
            showError(e);
        }
    }

    private static boolean samePassengers(List<Passenger> saved, List<Passenger> entered) {
        if (saved.size() != entered.size()) return false;
        for (int i = 0; i < saved.size(); i++) {
            Passenger before = saved.get(i);
            Passenger after = entered.get(i);
            if (before.getType() != after.getType() || before.getGender() != after.getGender()
                    || !before.getFullName().equals(after.getFullName())
                    || !before.getBirthDate().equals(after.getBirthDate())
                    || !Objects.equals(before.getPassportNumber(), after.getPassportNumber())) {
                return false;
            }
        }
        return true;
    }

    private void highlightInvalidFields() {
        for (PassengerRow row : rows) {
            row.highlightErrors();
        }
    }

    /** 승객 한 명의 입력 카드 */
    private static final class PassengerRow {

        private final PassengerType type;
        private final boolean needsPassport;
        private final LocalDate travelDate;
        private final boolean isDomestic;

        private final JPanel panel;
        private final JTextField lastName = new JTextField(10);
        private final JTextField firstName = new JTextField(12);
        private final JComboBox<Gender> gender = new JComboBox<>(Gender.values());
        private final JTextField birth = new JTextField(10);
        private final JTextField passport = new JTextField(11);

        private final JLabel ageStatusLabel = UiTheme.muted("생년월일 8자리를 입력하세요 (예: 19950315)");
        private final JLabel guardianLabel;
        private final Border defaultFieldBorder = new JTextField().getBorder();
        private final Border errorFieldBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.DANGER, 2),
                BorderFactory.createEmptyBorder(2, 4, 2, 4)
        );

        PassengerRow(int number, PassengerType type, boolean needsPassport, LocalDate travelDate, boolean isDomestic) {
            this.type = type;
            this.needsPassport = needsPassport;
            this.travelDate = travelDate;
            this.isDomestic = isDomestic;

            gender.setSelectedIndex(-1);
            installUppercaseFilter(lastName);
            installUppercaseFilter(firstName);
            installUppercaseFilter(passport);

            panel = UiTheme.card(new BorderLayout(0, 8));
            panel.setAlignmentX(Component.LEFT_ALIGNMENT);

            // 상단 헤더: 승객 번호 + 유형 + 나이 기준 안내
            JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            header.setOpaque(false);
            header.add(UiTheme.heading("승객 " + number + " · " + type.getDisplayName()));
            header.add(UiTheme.tag(getAgeRuleText(type, isDomestic), UiTheme.PRIMARY_LIGHT, UiTheme.PRIMARY));
            header.add(UiTheme.muted("여권과 동일한 영문 철자로 입력"));
            panel.add(header, BorderLayout.NORTH);

            // 중앙 입력 필드 영역
            JPanel fieldsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
            fieldsPanel.setOpaque(false);
            fieldsPanel.add(field("영문 성 (Last Name)", lastName));
            fieldsPanel.add(field("영문 이름 (First Name)", firstName));
            fieldsPanel.add(field("성별", gender));
            fieldsPanel.add(field("생년월일 (8자리)", birth));
            if (needsPassport) {
                fieldsPanel.add(field("여권번호", passport));
            }
            panel.add(fieldsPanel, BorderLayout.CENTER);

            // 하단 상태 안내 영역 (만 나이 실시간 표시 + 유아 보호자 안내)
            JPanel footer = new JPanel();
            footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
            footer.setOpaque(false);
            ageStatusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            footer.add(ageStatusLabel);

            if (type == PassengerType.INFANT) {
                String guide = needsPassport
                        ? "※ 유아는 성인 1명과 함께 탑승해야 합니다 (국제선 보호자 만 18세 이상)."
                        : "※ 유아는 성인 1명과 함께 탑승해야 합니다.";
                guardianLabel = new JLabel(guide);
                guardianLabel.setFont(UiTheme.font(java.awt.Font.PLAIN, 12));
                guardianLabel.setForeground(UiTheme.PRIMARY);
                guardianLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                footer.add(Box.createVerticalStrut(4));
                footer.add(guardianLabel);
            } else {
                guardianLabel = null;
            }
            panel.add(footer, BorderLayout.SOUTH);

            // 실시간 리스너 연결
            bindRealtimeListeners();
        }

        private void bindRealtimeListeners() {
            birth.getDocument().addDocumentListener(new SimpleDocListener(this::updateAgePreview));
            if (needsPassport) {
                passport.getDocument().addDocumentListener(new SimpleDocListener(this::validatePassportLive));
            }
        }

        private void updateAgePreview() {
            String text = birth.getText().trim();
            String digits = text.replaceAll("[^0-9]", "");
            if (digits.length() < 8) {
                ageStatusLabel.setText("생년월일 8자리를 입력하세요 (예: 19950315)");
                ageStatusLabel.setForeground(UiTheme.MUTED);
                return;
            }

            Optional<AgeCalculator.AgeResult> resOpt = AgeCalculator.tryCalculate(text, travelDate);
            if (resOpt.isEmpty()) {
                ageStatusLabel.setText("올바르지 않은 생년월일입니다.");
                ageStatusLabel.setForeground(UiTheme.DANGER);
                return;
            }

            AgeCalculator.AgeResult res = resOpt.get();
            PassengerType actualType = res.typeFor(isDomestic);
            if (res.isTooYoungToFly()) {
                ageStatusLabel.setText("탑승일 기준 생후 " + res.daysOld() + "일 — 생후 " + InfantPassenger.MIN_DAYS_OLD + "일 이후부터 탑승 가능합니다.");
                ageStatusLabel.setForeground(UiTheme.DANGER);
            } else if (actualType != type) {
                ageStatusLabel.setText("탑승일(" + travelDate + ") 기준 만 " + res.age() + "세 → '"
                        + actualType.getDisplayName() + "' 대상입니다. (" + type.getDisplayName() + " 기준과 다름)");
                ageStatusLabel.setForeground(UiTheme.DANGER);
            } else {
                ageStatusLabel.setText("탑승일(" + travelDate + ") 기준 만 " + res.age() + "세 (" + type.getDisplayName() + " 확인됨)");
                ageStatusLabel.setForeground(UiTheme.SUCCESS);
            }
        }

        private void validatePassportLive() {
            String text = passport.getText().trim();
            if (text.isEmpty()) {
                passport.setBorder(defaultFieldBorder);
                return;
            }
            if (Passenger.isValidPassportFormat(text)) {
                passport.setBorder(defaultFieldBorder);
            } else {
                passport.setBorder(errorFieldBorder);
            }
        }

        void updateGuardianInfo(String guardianName) {
            if (guardianLabel != null) {
                guardianLabel.setText("✓ 동반 성인 보호자 연결됨: " + guardianName);
                guardianLabel.setForeground(UiTheme.SUCCESS);
            }
        }

        void resetHighlights() {
            lastName.setBorder(defaultFieldBorder);
            firstName.setBorder(defaultFieldBorder);
            birth.setBorder(defaultFieldBorder);
            if (needsPassport) {
                passport.setBorder(defaultFieldBorder);
            }
        }

        void highlightErrors() {
            if (lastName.getText().trim().isEmpty()) {
                lastName.setBorder(errorFieldBorder);
            }
            if (firstName.getText().trim().isEmpty()) {
                firstName.setBorder(errorFieldBorder);
            }
            Optional<AgeCalculator.AgeResult> res = AgeCalculator.tryCalculate(birth.getText(), travelDate);
            if (res.isEmpty() || res.get().typeFor(isDomestic) != type || res.get().isTooYoungToFly()) {
                birth.setBorder(errorFieldBorder);
            }
            if (needsPassport && !Passenger.isValidPassportFormat(passport.getText().trim())) {
                passport.setBorder(errorFieldBorder);
            }
        }

        Passenger toPassenger() throws AirlineException {
            return PassengerFactory.create(
                    type,
                    lastName.getText(),
                    firstName.getText(),
                    (Gender) gender.getSelectedItem(),
                    AgeCalculator.parseBirthDate(birth.getText()),
                    passport.getText()
            );
        }

        void fill(Passenger passenger) {
            lastName.setText(passenger.getLastName());
            firstName.setText(passenger.getFirstName());
            gender.setSelectedItem(passenger.getGender());
            birth.setText(passenger.getBirthDate().toString().replace("-", ""));
            if (needsPassport) {
                passport.setText(passenger.getPassportNumber() == null ? "" : passenger.getPassportNumber());
            }
            updateAgePreview();
        }

        private static String getAgeRuleText(PassengerType type, boolean isDomestic) {
            return switch (type) {
                case ADULT -> isDomestic ? "만 13세 이상" : "만 12세 이상";
                case CHILD -> isDomestic ? "만 2세 ~ 12세" : "만 2세 ~ 11세";
                case INFANT -> "만 2세 미만 (좌석 미배정)";
            };
        }

        private static JComponent field(String label, JComponent input) {
            JPanel box = new JPanel();
            box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
            box.setOpaque(false);
            JLabel title = UiTheme.muted(label);
            title.setAlignmentX(Component.LEFT_ALIGNMENT);
            input.setAlignmentX(Component.LEFT_ALIGNMENT);
            box.add(title);
            box.add(Box.createVerticalStrut(3));
            box.add(input);
            return box;
        }

        private static void installUppercaseFilter(JTextField field) {
            if (field.getDocument() instanceof AbstractDocument doc) {
                doc.setDocumentFilter(new DocumentFilter() {
                    @Override
                    public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                            throws BadLocationException {
                        super.insertString(fb, offset, string == null ? null : string.toUpperCase(), attr);
                    }

                    @Override
                    public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                            throws BadLocationException {
                        super.replace(fb, offset, length, text == null ? null : text.toUpperCase(), attrs);
                    }
                });
            }
        }
    }

    private record SimpleDocListener(Runnable action) implements DocumentListener {
        @Override
        public void insertUpdate(DocumentEvent e) { action.run(); }
        @Override
        public void removeUpdate(DocumentEvent e) { action.run(); }
        @Override
        public void changedUpdate(DocumentEvent e) { action.run(); }
    }
}
