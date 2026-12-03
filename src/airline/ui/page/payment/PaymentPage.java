package airline.ui.page.payment;

import airline.domain.booking.Booking;
import airline.domain.booking.PriceBreakdown;
import airline.domain.booking.SegmentType;
import airline.domain.flight.Flight;
import airline.domain.passenger.Passenger;
import airline.exception.AirlineException;
import airline.payment.PaymentMethod;
import airline.policy.BaggagePolicy;
import airline.service.BookingRequest;
import airline.service.BookingService;
import airline.ui.AppContext;
import airline.ui.BasePanel;
import airline.ui.Screen;
import airline.ui.UiTheme;
import airline.util.Formats;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.stream.IntStream;

/** 구간별 수하물과 결제 수단을 선택하고, 예약 성공 시 예약 완료로 이동한다. */
public class PaymentPage extends BasePanel {

    private final JPanel baggageOptions = column();
    private final JPanel summary = column();
    private final PaymentMethodForm paymentForm = new PaymentMethodForm();
    private final JLabel totalLabel = UiTheme.title("");

    public PaymentPage(AppContext app) {
        super(app, Screen.PAYMENT);
        JPanel content = column();
        content.add(card("추가 위탁 수하물", baggageOptions));
        content.add(Box.createVerticalStrut(12));

        JPanel priceCard = card("요금 상세", summary);
        priceCard.add(totalLabel, BorderLayout.SOUTH);
        content.add(priceCard);
        content.add(Box.createVerticalStrut(12));
        content.add(card("결제 정보", paymentForm));
        setScrollableContent(content);

        addBackButton();
        JButton rules = UiTheme.secondaryButton("취소 규정");
        rules.addActionListener(e -> showCancellationRules());
        addFooterButton(rules);
        JButton pay = UiTheme.primaryButton("결제하기");
        pay.addActionListener(e -> pay());
        addFooterButton(pay);
    }

    @Override
    protected void onShow() {
        rebuildBaggageOptions(session().toRequest());
        refreshQuote();
    }

    private void rebuildBaggageOptions(BookingRequest request) {
        baggageOptions.removeAll();
        for (SegmentType segment : request.getItinerary().getSegments()) {
            BaggagePolicy policy = request.getItinerary().getFlight(segment).getBaggagePolicy();
            baggageOptions.add(UiTheme.heading(segment.getDisplayName()));
            baggageOptions.add(UiTheme.muted("무료 " + policy.getFreeAllowance(request.getItinerary().getCabin())
                    + " · 추가 " + policy.getExtraUnitName() + "당 " + Formats.money(policy.getExtraFeePerUnit())
                    + " · 최대 " + policy.getMaxExtraUnits() + "단위"));
            for (Passenger passenger : session().getSeatedPassengers()) {
                Integer[] units = IntStream.rangeClosed(0, policy.getMaxExtraUnits()).boxed().toArray(Integer[]::new);
                JComboBox<Integer> count = new JComboBox<>(units);
                count.setSelectedItem(request.getExtraBaggage(segment, passenger));
                count.addActionListener(e -> {
                    session().setExtraBaggage(segment, passenger, (Integer) count.getSelectedItem());
                    refreshQuote();
                });
                JLabel label = new JLabel(passenger.getFullName() + " (" + passenger.getType() + ")");
                label.setLabelFor(count);
                count.getAccessibleContext().setAccessibleName(segment.getDisplayName() + " "
                        + passenger.getFullName() + " 추가 수하물");
                JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
                row.setOpaque(false);
                row.add(label);
                row.add(count);
                baggageOptions.add(row);
            }
        }
        baggageOptions.revalidate();
        baggageOptions.repaint();
    }

    private void refreshQuote() {
        BookingService service = app.getBookingService();
        BookingRequest request = session().toRequest();
        PriceBreakdown total = PriceBreakdown.ZERO;
        summary.removeAll();
        for (SegmentType segment : request.getItinerary().getSegments()) {
            summary.add(UiTheme.heading(segment.getDisplayName()));
            PriceBreakdown subtotal = PriceBreakdown.ZERO;
            for (Passenger passenger : request.getPassengers()) {
                PriceBreakdown price = service.quote(request, segment, passenger);
                subtotal = subtotal.plus(price);
                summary.add(new JLabel(passenger.getFullName() + " · 운임 " + Formats.money(price.fare())
                        + " · 세금 " + Formats.money(price.tax()) + " · 좌석 " + Formats.money(price.seatFee())
                        + " · 수하물 " + Formats.money(price.baggageFee()) + " = " + Formats.money(price.total())));
            }
            summary.add(UiTheme.muted(segment.getDisplayName() + " 합계 " + Formats.money(subtotal.total())));
            total = total.plus(subtotal);
        }
        totalLabel.setText("총 결제 금액  " + Formats.money(total.total()));
        summary.revalidate();
        summary.repaint();
    }

    private void showCancellationRules() {
        BookingRequest request = session().toRequest();
        StringBuilder text = new StringBuilder();
        for (SegmentType segment : request.getItinerary().getSegments()) {
            Flight flight = request.getItinerary().getFlight(segment);
            text.append(segment.getDisplayName()).append(" ").append(flight.getFlightNumber()).append('\n')
                    .append(String.join("\n", flight.getCancellationPolicy().describeRules())).append("\n\n");
        }
        showInfo("취소 규정", text.toString().strip());
    }

    private void pay() {
        try {
            PaymentMethod method = paymentForm.createMethod();
            BookingService service = app.getBookingService();
            BookingRequest request = session().toRequest();
            long total = service.quoteTotal(request).total();
            if (!confirm("모의 결제 확인", Formats.money(total) + "을 " + method.getDisplayName()
                    + "로 결제할까요?\n" + method.getMaskedInfo())) {
                return;
            }
            if (service.quoteTotal(request).total() != total) {
                refreshQuote();
                showWarning("요금 변경", "요금이 변경되었습니다. 변경된 금액을 확인한 뒤 다시 결제해 주세요.");
                return;
            }
            Booking booking = service.createBooking(app.getCurrentUser(), request, method);
            session().completeBooking(booking);
            paymentForm.clearInputs();
            app.navigate(Screen.CONFIRMATION);
        } catch (AirlineException e) {
            showError(e);
        }
    }

    private static JPanel column() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        return panel;
    }

    private static JPanel card(String title, Component body) {
        JPanel panel = UiTheme.card(new BorderLayout(0, 8));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(UiTheme.heading(title), BorderLayout.NORTH);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }
}
