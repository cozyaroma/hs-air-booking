package airline.ui.page.payment;

import airline.exception.InvalidPaymentInfoException;
import airline.payment.BankTransferPayment;
import airline.payment.CreditCardPayment;
import airline.payment.PaymentFormats;
import airline.payment.PaymentMethod;
import airline.payment.SimplePayment;
import airline.ui.UiTheme;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/** 결제 수단에 맞는 입력을 받고 최종 형식 검사는 결제 객체에 맡긴다. */
final class PaymentMethodForm extends JPanel {
    private enum Method {
        SIMPLE("간편결제"), CREDIT_CARD("신용카드"), BANK_TRANSFER("계좌이체");

        private final String label;

        Method(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final JComboBox<Method> methodBox = new JComboBox<>(Method.values());
    private final JComboBox<String> provider = choices(SimplePayment.PROVIDERS);
    private final JComboBox<String> cardCompany = choices(CreditCardPayment.CARD_COMPANIES);
    private final JTextField cardNumber = new JTextField(20);
    private final JTextField expiry = new JTextField(5);
    private final JPasswordField cvc = new JPasswordField(4);
    private final JTextField birth = new JTextField(6);
    private final JPasswordField password = new JPasswordField(2);
    private final JComboBox<Integer> installments = new JComboBox<>(IntStream.rangeClosed(0,
            CreditCardPayment.MAX_INSTALLMENT_MONTHS).filter(months -> months != 1).boxed().toArray(Integer[]::new));
    private final JComboBox<String> bank = choices(BankTransferPayment.BANKS);
    private final JTextField account = new JTextField(16);
    private final JTextField holder = new JTextField(12);

    PaymentMethodForm() {
        super(new BorderLayout(0, 10));
        setOpaque(false);
        JPanel picker = fields();
        addField(picker, "결제 수단", methodBox);
        add(picker, BorderLayout.NORTH);

        // CardLayout은 같은 위치에 선택한 결제 수단의 입력란만 표시한다.
        CardLayout layout = new CardLayout();
        JPanel cards = new JPanel(layout);
        cards.setOpaque(false);
        JPanel simple = fields();
        addField(simple, "간편결제 제공사", provider);
        addCard(cards, Method.SIMPLE, simple);

        JPanel credit = fields();
        addField(credit, "카드사", cardCompany);
        addField(credit, "카드번호", cardNumber);
        addField(credit, "유효기간 (MM/YY)", expiry);
        addField(credit, "CVC", cvc);
        addField(credit, "생년월일 6자리 (YYMMDD)", birth);
        addField(credit, "카드 비밀번호 앞 2자리", password);
        addField(credit, "할부 개월 (0은 일시불)", installments);
        addCard(cards, Method.CREDIT_CARD, credit);
        cardNumber.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                String value = cardNumber.getText();
                if (value.matches("[0-9 -]+")) {
                    cardNumber.setText(PaymentFormats.formatCardNumber(PaymentFormats.digitsOnly(value)));
                }
            }
        });

        JPanel transfer = fields();
        addField(transfer, "은행", bank);
        addField(transfer, "계좌번호", account);
        addField(transfer, "예금주", holder);
        addCard(cards, Method.BANK_TRANSFER, transfer);

        methodBox.addActionListener(e -> layout.show(cards, selectedMethod().name()));
        add(cards, BorderLayout.CENTER);
        String testNumber = PaymentFormats.formatCardNumber(PaymentFormats.TEST_CARD_NUMBERS.get(0));
        add(UiTheme.muted("모의 결제입니다. 실제 정보를 입력하지 마세요. 테스트 카드번호 " + testNumber),
                BorderLayout.SOUTH);
    }

    PaymentMethod createMethod() throws InvalidPaymentInfoException {
        return switch (selectedMethod()) {
            case SIMPLE -> new SimplePayment((String) provider.getSelectedItem());
            case CREDIT_CARD -> creditCard();
            case BANK_TRANSFER -> new BankTransferPayment((String) bank.getSelectedItem(),
                    account.getText(), holder.getText());
        };
    }

    private CreditCardPayment creditCard() throws InvalidPaymentInfoException {
        char[] cvcValue = cvc.getPassword();
        char[] passwordValue = password.getPassword();
        try {
            return new CreditCardPayment((String) cardCompany.getSelectedItem(), cardNumber.getText(),
                    expiry.getText(), new String(cvcValue), birth.getText(), new String(passwordValue),
                    (Integer) installments.getSelectedItem());
        } finally {
            Arrays.fill(cvcValue, '\0');
            Arrays.fill(passwordValue, '\0');
        }
    }

    void clearInputs() {
        for (JTextField field : List.of(cardNumber, expiry, cvc, birth, password, account, holder)) {
            field.setText("");
        }
    }

    private Method selectedMethod() {
        return (Method) methodBox.getSelectedItem();
    }

    private static JComboBox<String> choices(List<String> values) {
        return new JComboBox<>(values.toArray(new String[0]));
    }

    private static JPanel fields() {
        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 4));
        panel.setOpaque(false);
        return panel;
    }

    private static void addCard(JPanel cards, Method method, JPanel fields) {
        JPanel card = new JPanel(new BorderLayout());
        card.setOpaque(false);
        card.add(fields, BorderLayout.NORTH);
        cards.add(card, method.name());
    }

    private static void addField(JPanel panel, String title, JComponent field) {
        JLabel label = UiTheme.muted(title);
        label.setLabelFor(field);
        panel.add(label);
        panel.add(field);
    }
}
