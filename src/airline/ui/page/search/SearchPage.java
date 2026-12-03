package airline.ui.page.search;

import airline.domain.booking.TripType;
import airline.domain.flight.Airport;
import airline.domain.flight.Flight;
import airline.domain.passenger.PassengerType;
import airline.domain.seat.CabinClass;
import airline.exception.AirlineException;
import airline.exception.InvalidPassengerException;
import airline.service.FlightSearchService;
import airline.service.SearchCriteria;
import airline.service.SearchResult;
import airline.ui.AppContext;
import airline.ui.BasePanel;
import airline.ui.Screen;
import airline.ui.UiTheme;

import javax.swing.ButtonGroup;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.text.ParseException;
import java.time.LocalDate;
import java.util.List;
import java.util.OptionalLong;
import java.util.function.Function;

/**
 * [A 담당] 항공권 검색 화면: 달력·날짜별 최저가·공항 교환·만 나이 계산기.
 * 기존 검색 서비스/세션 계약은 유지한다.
 */
public class SearchPage extends BasePanel {
    private static final String ALL_DESTINATIONS = "모든 목적지";

    private final JRadioButton oneWayButton = new JRadioButton("편도", true);
    private final JRadioButton roundTripButton = new JRadioButton("왕복");
    private final JComboBox<Airport> originBox = new JComboBox<>();
    private final JComboBox<Object> destinationBox = new JComboBox<>();
    private final JComboBox<CabinClass> cabinBox = new JComboBox<>(CabinClass.values());
    private final JSpinner adultSpinner = new JSpinner(new SpinnerNumberModel(1, 0, 9, 1));
    private final JSpinner childSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 8, 1));
    private final JSpinner infantSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 9, 1));
    private final List<JSpinner> passengerSpinners = List.of(adultSpinner, childSpinner, infantSpinner);
    private final CalendarPicker departurePicker = new CalendarPicker("가는 날 선택", d -> refreshDateAvailability());
    private final CalendarPicker returnPicker = new CalendarPicker("오는 날 선택", d -> updateTripDates());
    private final JButton swapButton = UiTheme.secondaryButton("출발 ⇄ 도착 바꾸기");
    private final JButton ageButton = UiTheme.secondaryButton("만 나이 계산기");
    private final JLabel returnLabel = UiTheme.heading("오는 날");
    private final JLabel dateError = errorLabel();
    private final JLabel passengerError = errorLabel();

    public SearchPage(AppContext app) {
        super(app, Screen.SEARCH);
        ButtonGroup tripGroup = new ButtonGroup();
        tripGroup.add(oneWayButton);
        tripGroup.add(roundTripButton);
        oneWayButton.addActionListener(e -> updateTripType());
        roundTripButton.addActionListener(e -> updateTripType());
        originBox.addActionListener(e -> reloadDestinations());
        destinationBox.addActionListener(e -> refreshDateAvailability());
        cabinBox.addActionListener(e -> refreshDateAvailability());
        swapButton.addActionListener(e -> swapAirports());
        ageButton.addActionListener(e -> AgeCalculatorDialog.show(this,
                departurePicker.getSelectedDate(), (Airport) originBox.getSelectedItem(), selectedDestination()));
        for (JSpinner spinner : passengerSpinners) {
            JSpinner.NumberEditor editor = (JSpinner.NumberEditor) spinner.getEditor();
            // 검색을 누를 때 방금 입력한 값도 검사하도록 포커스가 바뀌어도 값을 보존한다.
            editor.getTextField().setFocusLostBehavior(JFormattedTextField.PERSIST);
            spinner.addChangeListener(e -> setError(passengerError, ""));
        }

        JPanel form = UiTheme.card(new GridBagLayout());
        int row = 0;
        addRow(form, row++, "여정", flow(oneWayButton, roundTripButton));
        addRow(form, row++, "출발지", originBox);
        addRow(form, row++, "도착지", flow(destinationBox, swapButton));
        addRow(form, row++, "가는 날", departurePicker);
        addRow(form, row++, returnLabel, returnPicker);
        addRow(form, row++, new JLabel(), dateError);
        addRow(form, row++, "좌석 등급", cabinBox);
        addRow(form, row++, PassengerType.ADULT.getDisplayName(),
                flow(adultSpinner, UiTheme.muted(PassengerType.ADULT.getAgeGuide())));
        addRow(form, row++, PassengerType.CHILD.getDisplayName(),
                flow(childSpinner, UiTheme.muted(PassengerType.CHILD.getAgeGuide())));
        addRow(form, row++, PassengerType.INFANT.getDisplayName(),
                flow(infantSpinner, UiTheme.muted(PassengerType.INFANT.getAgeGuide())));
        addRow(form, row++, new JLabel(), passengerError);
        addRow(form, row, "승객 안내", flow(ageButton, FareGuide.button(this)));
        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        wrapper.setOpaque(false);
        wrapper.add(form);
        setScrollableContent(wrapper);

        JButton searchButton = UiTheme.primaryButton("항공권 검색");
        searchButton.addActionListener(e -> search());
        addFooterButton(searchButton);
        updateTripType();
    }

    @Override
    protected void onShow() {
        setError(passengerError, "");
        FlightSearchService service = app.getSearchService();
        if (originBox.getItemCount() == 0) {
            originBox.setModel(new DefaultComboBoxModel<>(service.getOrigins().toArray(new Airport[0])));
            reloadDestinations();
        }
        refreshDateAvailability(); // 시연용 시각 이동을 반영
        updateTripType();
    }

    private void reloadDestinations() {
        Airport origin = (Airport) originBox.getSelectedItem();
        Airport oldDestination = selectedDestination();
        List<Airport> destinations = origin == null ? List.of() : app.getSearchService().getDestinations(origin);
        DefaultComboBoxModel<Object> options = new DefaultComboBoxModel<>();
        options.addElement(ALL_DESTINATIONS);
        destinations.forEach(options::addElement);
        if (oldDestination != null && destinations.contains(oldDestination)) options.setSelectedItem(oldDestination);
        destinationBox.setModel(options);
        refreshDateAvailability();
    }

    private Airport selectedDestination() {
        return destinationBox.getSelectedItem() instanceof Airport airport ? airport : null;
    }

    /** 공용 서비스에 존재하는 양방향 노선인 경우에만 출발지와 도착지를 바꾼다. */
    private void swapAirports() {
        Airport origin = (Airport) originBox.getSelectedItem();
        Airport destination = selectedDestination();
        if (origin == null || destination == null) return;
        if (!app.getSearchService().getDestinations(destination).contains(origin)) {
            showWarning("노선 변경", "역방향 항공권이 없어 출발지와 도착지를 바꿀 수 없습니다.");
            return;
        }
        originBox.setSelectedItem(destination); // 출발지 이벤트가 도착지 목록을 다시 채운다.
        destinationBox.setSelectedItem(origin);
        refreshDateAvailability();
    }

    /** 노선·좌석 등급별 운항 스케줄이 없는 날짜를 달력에서 비활성화. */
    private void refreshDateAvailability() {
        if (app == null) return;
        FlightSearchService search = app.getSearchService();
        LocalDate first = search.getFirstSearchableDate();
        LocalDate last = search.getLastSearchableDate();
        Airport origin = (Airport) originBox.getSelectedItem();
        Airport destination = selectedDestination();
        CabinClass cabin = (CabinClass) cabinBox.getSelectedItem();
        LocalDate oldDeparture = departurePicker.getSelectedDate();
        LocalDate oldReturn = returnPicker.getSelectedDate();
        List<Airport> destinations = origin == null || cabin == null ? List.of()
                : destination == null ? search.getDestinations(origin) : List.of(destination);
        swapButton.setEnabled(destination != null);

        Function<LocalDate, OptionalLong> outboundFare =
                day -> DestinationSearch.lowestAdultFare(search, origin, destinations, day, cabin, false);
        departurePicker.setRange(first, last);
        departurePicker.setAvailability(day -> outboundFare.apply(day).isPresent());
        departurePicker.setLowestPriceProvider(outboundFare);
        if (oldDeparture != null && departurePicker.isSelectable(oldDeparture)) {
            departurePicker.setSelectedDate(oldDeparture);
        } else {
            // 기본은 내일, 해당 노선에 항공권이 없으면 가능한 첫날
            departurePicker.setSelectedDate(firstAvailable(departurePicker, first.plusDays(1), last));
            if (departurePicker.getSelectedDate() == null) {
                departurePicker.setSelectedDate(firstAvailable(departurePicker, first, last));
            }
        }
        LocalDate departure = departurePicker.getSelectedDate();
        // 모든 목적지에서는 선택한 가는 날에 출발할 수 있는 노선의 오는 편만 살펴본다.
        List<Airport> returnDestinations = destination == null && departure != null
                ? destinations.stream().filter(airport ->
                        search.findLowestAdultPrice(origin, airport, departure, cabin).isPresent()).toList()
                : destinations;
        Function<LocalDate, OptionalLong> inboundFare =
                day -> DestinationSearch.lowestAdultFare(search, origin, returnDestinations, day, cabin, true);
        returnPicker.setRange(departure == null ? first : departure, last);
        returnPicker.setAvailability(day -> inboundFare.apply(day).isPresent());
        returnPicker.setLowestPriceProvider(inboundFare);
        if (oldReturn != null && returnPicker.isSelectable(oldReturn)) {
            returnPicker.setSelectedDate(oldReturn);
        } else if (roundTripButton.isSelected()) {
            LocalDate suggested = departure == null ? first : departure.plusDays(2);
            returnPicker.setSelectedDate(firstAvailable(returnPicker, suggested, last));
            if (returnPicker.getSelectedDate() == null && departure != null) {
                returnPicker.setSelectedDate(firstAvailable(returnPicker, departure, last));
            }
        }
        updateTripDates();
    }

    private static LocalDate firstAvailable(CalendarPicker picker, LocalDate from, LocalDate last) {
        for (LocalDate date = from; !date.isAfter(last); date = date.plusDays(1)) {
            if (picker.isSelectable(date)) return date;
        }
        return null;
    }

    private void updateTripDates() {
        boolean roundTrip = roundTripButton.isSelected();
        LocalDate departure = roundTrip ? departurePicker.getSelectedDate() : null;
        LocalDate back = roundTrip ? returnPicker.getSelectedDate() : null;
        departurePicker.setTripDates(departure, back);
        returnPicker.setTripDates(departure, back);
        setError(dateError, "");
    }

    private void updateTripType() {
        boolean roundTrip = roundTripButton.isSelected();
        returnLabel.setVisible(roundTrip);
        returnPicker.setVisible(roundTrip);
        if (roundTrip) refreshDateAvailability();
        else updateTripDates();
        revalidate();
        repaint();
    }

    private void search() {
        setError(dateError, "");
        setError(passengerError, "");
        TripType tripType = roundTripButton.isSelected() ? TripType.ROUND_TRIP : TripType.ONE_WAY;
        LocalDate departure = departurePicker.getSelectedDate();
        LocalDate back = roundTripButton.isSelected() ? returnPicker.getSelectedDate() : null;
        if (departure == null) {
            setError(dateError, "가는 날을 선택해 주세요.");
            return;
        }
        if (tripType == TripType.ROUND_TRIP && (back == null || back.isBefore(departure))) {
            setError(dateError, "오는 날은 가는 날과 같거나 그 이후로 선택해 주세요.");
            return;
        }
        try {
            for (JSpinner spinner : passengerSpinners) {
                JSpinner.NumberEditor editor = (JSpinner.NumberEditor) spinner.getEditor();
                Integer.parseInt(editor.getTextField().getText());
                spinner.commitEdit();
            }
        } catch (NumberFormatException | ParseException e) {
            setError(passengerError, "각 승객 인원을 선택 가능한 범위의 정수로 입력해 주세요.");
            return;
        }
        Airport origin = (Airport) originBox.getSelectedItem();
        Airport destination = selectedDestination();
        Function<Airport, SearchCriteria> criteriaFor = airport -> new SearchCriteria(tripType, origin, airport,
                departure, back, (CabinClass) cabinBox.getSelectedItem(),
                (Integer) adultSpinner.getValue(), (Integer) childSpinner.getValue(), (Integer) infantSpinner.getValue());
        try {
            FlightSearchService service = app.getSearchService();
            if (destination == null) {
                List<DestinationSearch.Offer> offers =
                        DestinationSearch.findOffers(service, service.getDestinations(origin), criteriaFor);
                if (offers.isEmpty()) {
                    showNoResults();
                } else {
                    DestinationResultsDialog.show(this, offers)
                            .ifPresent(offer -> openFlightSelection(offer.result(), offer.outbound()));
                }
                return;
            }

            SearchResult result = service.search(criteriaFor.apply(destination));
            if (!result.hasOptions() || result.criteria().isRoundTrip()
                    && result.outbound().stream().noneMatch(flight -> !result.inboundOptionsFor(flight).isEmpty())) {
                showNoResults();
                return;
            }
            openFlightSelection(result, null);
        } catch (InvalidPassengerException e) {
            setError(passengerError, e.getMessage());
        } catch (AirlineException e) {
            showError(e);
        }
    }

    private void showNoResults() {
        showInfo("검색 결과 없음", "조건에 맞는 항공권이 없습니다. 날짜나 인원을 바꿔 보세요.");
    }

    private void openFlightSelection(SearchResult result, Flight outbound) {
        session().startSearch(result.criteria(), result);
        if (outbound != null) session().selectOutbound(outbound);
        app.navigate(Screen.FLIGHT_SELECT);
    }

    private static JLabel errorLabel() {
        JLabel label = UiTheme.muted("");
        label.setForeground(UiTheme.DANGER);
        label.setVisible(false);
        return label;
    }

    private static void setError(JLabel label, String message) {
        label.setText(message);
        label.setVisible(!message.isEmpty());
    }

    private static void addRow(JPanel form, int row, String label, Component field) {
        addRow(form, row, UiTheme.heading(label), field);
    }

    private static void addRow(JPanel form, int row, Component label, Component field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(6, 4, 6, 16);
        c.anchor = GridBagConstraints.WEST;
        form.add(label, c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, c);
    }

    private static JPanel flow(Component... components) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panel.setOpaque(false);
        for (Component component : components) {
            if (component instanceof JRadioButton radio) radio.setOpaque(false);
            panel.add(component);
        }
        return panel;
    }
}
