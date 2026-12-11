import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

// 4x4 색상판을 이용한 미니 LED 전광판.
public class Plate4x4Frame extends JFrame {

    private static final String NAME = "장영찬";
    private static final String STUDENT_ID = "21011896";
    private static final int SIDE = 4;
    private static final Color OFF = new Color(35, 39, 47);

    private final Color[] color = {
        Color.WHITE, Color.GRAY, Color.RED, Color.BLUE,
        Color.GREEN, Color.YELLOW, Color.ORANGE, Color.PINK,
        Color.CYAN, Color.MAGENTA, Color.BLACK, Color.DARK_GRAY,
        Color.LIGHT_GRAY, new Color(128, 0, 128),
        new Color(165, 42, 42), new Color(0, 128, 128)
    };
    private final JLabel[] label = new JLabel[16];
    // 0: 비움, 1: 전체, 2: 좌상, 3: 우상, 4: 우하, 5: 좌하 삼각형
    private final int[] pixels = new int[16];
    static final String[] SHAPE_NAMES = {"비움", "전체 채움", "◤ 좌상", "◥ 우상", "◢ 우하", "◣ 좌하"};
    private final JCheckBox detailItem = new JCheckBox("정밀 모드 (대각선 표현)", true);
    private final JCheckBox gridItem = new JCheckBox("4×4 격자선 표시", true);
    private final String[] patternNames = {
        "오른쪽 화살표", "왼쪽 화살표", "위쪽 화살표", "아래쪽 화살표", "X 표시", "하트"
    };
    
    // 정밀 패턴: 한 문자당 JLabel 한 개. 화살표는 회전으로 생성.
    static final int[] RIGHT_ARROW = decode("0050111511120020");
    static final int[] HEART = decode("4545111131120320");
    static final int[] CROSS = decode("1541311241151231");
    private Color onColor = Color.CYAN;
    private boolean colorMode = true;
    private int nextPattern = 0;
    private final Timer timer;
    private final JCheckBox playItem = new JCheckBox("자동 재생 (1초 간격)");
    private String currentName = "기본 16색";

    public Plate4x4Frame() {
        super("4x4 Color 프레임 - " + NAME + " " + STUDENT_ID);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // 고정 조건 : contentPane 자체에 4x4 GridLayout과 JLabel 16개 배치
        Container c = getContentPane();
        c.setLayout(new GridLayout(4, 4));
        for (int i = 0; i < label.length; i++) {
            final int index = i;
            label[i] = new DiagonalLabel();
            label[i].setOpaque(true);
            label[i].setBackground(color[i]);
            label[i].setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            label[i].addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (!SwingUtilities.isLeftMouseButton(e)) return;
                    stopPlayback();
                    if (colorMode) {
                        JOptionPane.showMessageDialog(Plate4x4Frame.this,
                            "'화면 → 직접 그리기'를 선택하거나 기호를 불러온 뒤\n"
                            + "칸을 클릭하면 채움 모양을 바꿀 수 있습니다.",
                            "편집 안내", JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }
                    pixels[index] = detailItem.isSelected()
                        ? (pixels[index] + 1) % SHAPE_NAMES.length
                        : (pixels[index] == 0 ? 1 : 0);
                    currentName = "직접 편집";
                    render();
                }
            });
            c.add(label[i]);
        }

        timer = new Timer(1000, e -> showNextPattern());
        createMenus();
        render();
        setSize(520, 540);
        setMinimumSize(new Dimension(360, 380));
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void createMenus() {
        JMenuBar bar = new JMenuBar();
        JMenu screen = new JMenu("화면");
        addItem(screen, "기본 16색으로 복원", () -> {
            stopPlayback();
            colorMode = true;
            currentName = "기본 16색";
            render();
        });
        addItem(screen, "직접 그리기 (바둑판 모두 끄기)", () -> {
            stopPlayback();
            colorMode = false;
            java.util.Arrays.fill(pixels, 0);
            currentName = "직접 편집";
            render();
        });
        screen.addSeparator();
        detailItem.addActionListener(e -> {
            stopPlayback();
            render(); // 표시만 바꾸므로 다시 켜면 기존 삼각형이 복원.
        });
        screen.add(detailItem);
        gridItem.addActionListener(e -> render());
        screen.add(gridItem);
        bar.add(screen);

        JMenu symbols = new JMenu("기호");
        for (int i = 0; i < patternNames.length; i++) {
            final int index = i;
            addItem(symbols, patternNames[i], () -> {
                stopPlayback();
                loadPattern(index);
                nextPattern = (index + 1) % patternNames.length;
            });
        }
        bar.add(symbols);

        JMenu edit = new JMenu("편집");
        addItem(edit, "오른쪽으로 90도 회전", () -> transform(true));
        addItem(edit, "좌우 반전", () -> transform(false));
        addItem(edit, "LED 색상 선택", () -> {
            stopPlayback();
            Color selected = JColorChooser.showDialog(this, "켜진 LED의 색상", onColor);
            if (selected != null) {
                if (selected.equals(OFF)) {
                    JOptionPane.showMessageDialog(this,
                        "꺼진 LED와 구분할 수 있도록 다른 색을 선택하세요.");
                } else {
                    onColor = selected;
                    render();
                }
            }
        });
        bar.add(edit);

        JMenu playback = new JMenu("재생");
        playItem.addActionListener(e -> {
            if (playItem.isSelected()) {
                showNextPattern();
                timer.start();
            } else {
                stopPlayback();
            }
        });
        playback.add(playItem);
        bar.add(playback);

        JMenu help = new JMenu("도움말");
        addItem(help, "사용법", () -> JOptionPane.showMessageDialog(this,
            "1. 시작 화면은 기본 16색 바둑판입니다.\n"
            + "2. 정밀 모드에서 클릭시: 공백 → 채움 → ◤ → ◥ → ◢ → ◣\n"
            + "3. 직접 그리기는 빈 화면에서 편집을 시작합니다.\n"
            + "4. 기호 메뉴에서 원하는 픽셀 기호를 선택하세요.\n"
            + "5. 편집 메뉴에서 회전, 반전, LED 색상 변경이 가능합니다.\n"
            + "6. 자동 재생은 6개 기호를 1초마다 순서대로 표시합니다.\n"
            + "7. 편집하거나 다른 화면을 선택하면 재생이 멈춥니다.\n"
            + "8. 화면 메뉴의 '대각선 정밀 표현'으로 일반/정밀을 비교하세요.\n"
            + "    일반 모드에서는 삼각형도 전체 채움으로 표시합니다.\n"
            + "    전환만 하면 원본 유지, 클릭한 칸은 새 모양으로 변경됩니다.\n"
            + "9. 격자선 표시로 4×4 구조를 확인할 수 있습니다.",
            "미니 LED 전광판 사용법", JOptionPane.INFORMATION_MESSAGE));
        bar.add(help);
        setJMenuBar(bar);
    }

    private void addItem(JMenu menu, String text, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        item.addActionListener(e -> action.run());
        menu.add(item);
    }

    private void loadPattern(int index) {
        colorMode = false;
        currentName = patternNames[index];
        int[] source;
        if (index < 4) {
            source = RIGHT_ARROW.clone();
            int turns = new int[] {0, 2, 3, 1}[index];
            for (int i = 0; i < turns; i++) source = transformed(source, true);
        } else {
            source = index == 4 ? CROSS : HEART;
        }
        System.arraycopy(source, 0, pixels, 0, pixels.length);
        render();
    }

    private void showNextPattern() {
        loadPattern(nextPattern);
        nextPattern = (nextPattern + 1) % patternNames.length;
    }

    private void stopPlayback() {
        timer.stop();
        playItem.setSelected(false);
        updateTitle();
    }

    private void transform(boolean rotate) {
        stopPlayback();
        if (colorMode) {
            JOptionPane.showMessageDialog(this, "먼저 기호 또는 직접 그리기 화면을 선택하세요.");
            return;
        }
        int[] result = transformed(pixels, rotate);
        System.arraycopy(result, 0, pixels, 0, pixels.length);
        currentName = rotate ? "편집 — 90도 회전" : "편집 — 좌우 반전";
        render();
    }

    private void render() {
        for (int i = 0; i < label.length; i++) {
            DiagonalLabel cell = (DiagonalLabel) label[i];
            int visibleShape = detailItem.isSelected() ? pixels[i] : (pixels[i] == 0 ? 0 : 1);
            cell.shape = colorMode ? 0 : visibleShape;
            cell.ink = onColor;
            cell.showGrid = !colorMode && gridItem.isSelected();
            cell.setBackground(colorMode ? color[i] : OFF);
            Color rgb = colorMode ? color[i] : onColor;
            cell.setToolTipText(
                (i / SIDE + 1) + "행 " + (i % SIDE + 1) + "열 | "
                + (colorMode ? "기본 색상" : SHAPE_NAMES[visibleShape])
                + " | " + (colorMode ? "" : "LED ")
                + "RGB(" + rgb.getRed() + ", " + rgb.getGreen() + ", " + rgb.getBlue() + ")");
            cell.repaint();
        }
        updateTitle();
    }

    private void updateTitle() {
        setTitle("4x4 Color 프레임 - " + NAME + " " + STUDENT_ID
            + " | " + currentName + (colorMode ? "" : (detailItem.isSelected() ? " [정밀]" : " [일반]"))
            + (playItem.isSelected() ? " [자동 재생]" : ""));
    }

    static int[] decode(String text) {
        if (text.length() != SIDE * SIDE) throw new IllegalArgumentException("16칸이 필요합니다.");
        int[] result = new int[SIDE * SIDE];
        for (int i = 0; i < result.length; i++) {
            result[i] = text.charAt(i) - '0';
            if (result[i] < 0 || result[i] > 5) throw new IllegalArgumentException("잘못된 모양");
        }
        return result;
    }

    // 위치와 삼각형 방향을 함께 변환한다. 0과 1은 방향이 없음.
    static int[] transformed(int[] source, boolean rotate) {
        int[] result = new int[SIDE * SIDE];
        int[] mirror = {0, 1, 3, 2, 5, 4};
        for (int row = 0; row < SIDE; row++) {
            for (int col = 0; col < SIDE; col++) {
                int shape = source[row * SIDE + col];
                int changed = rotate ? (shape < 2 ? shape : 2 + (shape - 2 + 1) % 4)
                                     : mirror[shape];
                int newRow = rotate ? col : row;
                int newCol = SIDE - 1 - (rotate ? row : col);
                result[newRow * SIDE + newCol] = changed;
            }
        }
        return result;
    }

    /** JLabel 한 개 안에 배경색과 전경색 삼각형을 그림 */
    static class DiagonalLabel extends JLabel {
        int shape = 0;
        Color ink = Color.CYAN;
        boolean showGrid = false;

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g); // setBackground()로 지정한 바탕을 먼저 그림
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                int w = getWidth();
                int h = getHeight();
                g2.setColor(ink);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                    RenderingHints.VALUE_ANTIALIAS_ON);
                switch (shape) {
                    case 1: g2.fillRect(0, 0, w, h); break;
                    case 2: g2.fillPolygon(new int[]{0, w, 0}, new int[]{0, 0, h}, 3); break;
                    case 3: g2.fillPolygon(new int[]{0, w, w}, new int[]{0, 0, h}, 3); break;
                    case 4: g2.fillPolygon(new int[]{w, w, 0}, new int[]{0, h, h}, 3); break;
                    case 5: g2.fillPolygon(new int[]{0, w, 0}, new int[]{0, h, h}, 3); break;
                    default: break;
                }
                if (showGrid) {
                    g2.setColor(new Color(130, 140, 155, 110));
                    g2.drawRect(0, 0, w - 1, h - 1);
                }
            } finally {
                g2.dispose();
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Plate4x4Frame());
    }
}
