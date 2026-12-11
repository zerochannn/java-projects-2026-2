import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public class MoneyChangerFrame extends JFrame {
    private static final int[] UNIT = {50000, 10000, 1000, 500, 100, 50, 10, 1};
    private static final String[] UNIT_LABEL = {
        "오만원권", "만원권", "천원권", "500원", "100원", "50원", "10원", "1원"
    };
    private static final String KOREAN_DIGITS = "영일이삼사오육칠팔구";
    private static final char[] LARGE_UNIT = {'억', '만'};
    private static final int[] LARGE_VALUE = {100000000, 10000};
    private static final Pattern ARABIC_AMOUNT =
        Pattern.compile("[0-9]+|[0-9]{1,3}(?:,[0-9]{3})++");
    private static final String FORMAT_ERROR =
        "금액 형식이 올바르지 않습니다.\n45600 (45,600) 또는 사만오천육백원처럼 입력하세요.";
    private static final String RANGE_ERROR = "금액은 2,147,483,647원까지 입력할 수 있습니다.";
    private static final String EMPTY_RESULT = "환산 금액  —";

    public MoneyChangerFrame() {
        setTitle("Money Changer - 장영찬 21011896");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        MyPanel panel = new MyPanel();
        setContentPane(panel);
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
        panel.source.requestFocusInWindow();
    }

    private static class MyPanel extends JPanel {
        private final JTextField source = new JTextField(20);
        private final JTextField[] result = new JTextField[UNIT.length];
        private final JLabel amountLabel = new JLabel(EMPTY_RESULT, SwingConstants.CENTER);
        private final NumberFormat wonFormat = NumberFormat.getIntegerInstance(Locale.KOREA);

        MyPanel() {
            setBackground(new Color(255, 246, 191));
            setBorder(BorderFactory.createEmptyBorder(14, 18, 16, 18));
            setLayout(new BorderLayout(0, 9));

            JPanel inputPanel = new JPanel(new BorderLayout(8, 0));
            inputPanel.setOpaque(false);
            JLabel inputLabel = new JLabel("금액");
            inputLabel.setLabelFor(source);
            inputPanel.add(inputLabel, BorderLayout.WEST);
            inputPanel.add(source, BorderLayout.CENTER);
            JButton calcBtn = new JButton("계산");
            inputPanel.add(calcBtn, BorderLayout.EAST);
            add(inputPanel, BorderLayout.NORTH);

            JPanel countPanel = new JPanel(new GridLayout(UNIT.length, 2, 12, 3));
            countPanel.setOpaque(false);
            for (int i = 0; i < UNIT.length; i++) {
                JLabel label = new JLabel(UNIT_LABEL[i], SwingConstants.RIGHT);
                result[i] = new JTextField(8);
                result[i].setEditable(false);
                result[i].setHorizontalAlignment(JTextField.CENTER);
                label.setLabelFor(result[i]);
                countPanel.add(label);
                countPanel.add(result[i]);
            }
            JPanel countWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
            countWrapper.setOpaque(false);
            countWrapper.add(countPanel);
            add(countWrapper, BorderLayout.CENTER);

            amountLabel.setPreferredSize(new Dimension(220, 22));
            add(amountLabel, BorderLayout.SOUTH);

            calcBtn.addActionListener(event -> calculate());
            source.addActionListener(event -> calculate());
        }

        private void calculate() {
            int amount;
            try {
                amount = parseAmount(source.getText());
            } catch (IllegalArgumentException error) {
                amountLabel.setText(EMPTY_RESULT);
                for (JTextField field : result) {
                    field.setText("");
                }
                JOptionPane.showMessageDialog(this, error.getMessage(), "입력 오류",
                    JOptionPane.WARNING_MESSAGE);
                source.requestFocusInWindow();
                source.selectAll();
                return;
            }

            amountLabel.setText("환산 금액  " + wonFormat.format(amount) + "원");
            int remaining = amount;
            for (int i = 0; i < UNIT.length; i++) {
                result[i].setText(Integer.toString(remaining / UNIT[i]));
                remaining %= UNIT[i];
            }
        }
    }

    static int parseAmount(String input) {
        String amount = input.trim();
        if (amount.endsWith("원")) {
            amount = amount.substring(0, amount.length() - 1).trim();
        }
        if (amount.isEmpty()) {
            throw new IllegalArgumentException("금액을 입력하세요.");
        }
        if (amount.startsWith("-") || amount.startsWith("−")) {
            throw new IllegalArgumentException("금액은 0원 이상이어야 합니다.");
        }
        if (ARABIC_AMOUNT.matcher(amount).matches()) {
            return parseArabicAmount(amount);
        }

        // 억과 만의 앞부분을 각각 계산하고 단위의 값과 곱한다.
        long total = 0;
        for (int i = 0; i < LARGE_UNIT.length; i++) {
            int unitIndex = amount.indexOf(LARGE_UNIT[i]);
            if (unitIndex < 0) {
                continue;
            }
            String section = amount.substring(0, unitIndex).trim();
            int coefficient = section.isEmpty() && total == 0 ? 1 : parseSection(section);
            if (coefficient == 0 || (total > 0 && coefficient >= 10000)) {
                throw new IllegalArgumentException(FORMAT_ERROR);
            }
            total += (long) coefficient * LARGE_VALUE[i];
            amount = amount.substring(unitIndex + 1).trim();
        }

        if (!amount.isEmpty()) {
            int remainder = parseSection(amount);
            if (total > 0 && remainder >= 10000) {
                throw new IllegalArgumentException(FORMAT_ERROR);
            }
            total += remainder;
        }
        if (total > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(RANGE_ERROR);
        }
        return (int) total;
    }

    private static int parseSection(String section) {
        if (section.isEmpty()) {
            throw new IllegalArgumentException(FORMAT_ERROR);
        }
        if (ARABIC_AMOUNT.matcher(section).matches()) {
            return parseArabicAmount(section);
        }

        // 천, 백, 십을 큰 순서로 읽고, 단위가 없는 끝부분을 더한다.
        int sum = 0;
        int previousUnit = 10000;
        int start = 0;
        for (int i = 0; i < section.length(); i++) {
            int unit = smallUnitValue(section.charAt(i));
            if (unit == 0) {
                continue;
            }
            String prefix = section.substring(start, i).trim();
            int digit = prefix.isEmpty() ? 1 : parseDigit(prefix);
            if (unit >= previousUnit || digit == 0) {
                throw new IllegalArgumentException(FORMAT_ERROR);
            }
            sum += digit * unit;
            previousUnit = unit;
            start = i + 1;
        }

        String tail = section.substring(start).trim();
        if (tail.isEmpty()) {
            return sum;
        }
        int remainder = ARABIC_AMOUNT.matcher(tail).matches()
            ? parseArabicAmount(tail) : parseDigit(tail);
        if (remainder >= previousUnit) {
            throw new IllegalArgumentException(FORMAT_ERROR);
        }
        return sum + remainder;
    }

    private static int smallUnitValue(char unit) {
        switch (unit) {
            case '천': return 1000;
            case '백': return 100;
            case '십': return 10;
            default: return 0;
        }
    }

    private static int parseDigit(String text) {
        if (text.length() == 1) {
            char digit = text.charAt(0);
            if (digit >= '0' && digit <= '9') {
                return digit - '0';
            }
            int value = digit == '공' ? 0 : KOREAN_DIGITS.indexOf(digit);
            if (value >= 0) {
                return value;
            }
        }
        throw new IllegalArgumentException(FORMAT_ERROR);
    }

    private static int parseArabicAmount(String amount) {
        try {
            return Integer.parseInt(amount.replace(",", ""));
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException(RANGE_ERROR);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MoneyChangerFrame::new);
    }
}
