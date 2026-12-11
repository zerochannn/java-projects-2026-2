import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public class BlockMovingByKeyFrame extends JFrame {
    private static final String STUDENT = "장영찬 21011896";
    private static final Color BAR_COLOR = new Color(0xF1F4FB);
    private static final Color TEXT_COLOR = new Color(0x172341);

    public BlockMovingByKeyFrame() {
        super("블록 이동 - " + STUDENT);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        Container content = getContentPane();
        content.setLayout(new BorderLayout());

        JLabel instructions = new JLabel("상하좌우 키로 블록 이동   ·   " + STUDENT);
        instructions.setFont(new Font(Font.DIALOG, Font.BOLD, 14));
        instructions.setForeground(TEXT_COLOR);
        instructions.setBackground(BAR_COLOR);
        instructions.setOpaque(true);
        instructions.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        content.add(instructions, BorderLayout.NORTH);

        JLabel challengeStatus = new JLabel();
        challengeStatus.setFont(new Font(Font.DIALOG, Font.BOLD, 13));
        challengeStatus.setForeground(TEXT_COLOR);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(BAR_COLOR);
        footer.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        JLabel challengeInstructions = new JLabel("★ 목표   ·   R 새 목표");
        challengeInstructions.setFont(new Font(Font.DIALOG, Font.PLAIN, 13));
        challengeInstructions.setForeground(TEXT_COLOR);
        footer.add(challengeInstructions, BorderLayout.WEST);
        footer.add(challengeStatus, BorderLayout.EAST);
        content.add(footer, BorderLayout.SOUTH);

        MyPanel gridPanel = new MyPanel(challengeStatus);
        content.add(gridPanel, BorderLayout.CENTER);

        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
        setVisible(true);
        gridPanel.requestFocusInWindow();
    }

    static class MyPanel extends JPanel {
        private static final int ROWS = 5;
        private static final int COLS = 5;
        private static final int START_ROW = ROWS / 2;
        private static final int START_COL = COLS / 2;
        private static final Color BLOCKCOLOR = Color.BLUE;
        private static final Color LINECOLOR = Color.PINK;
        private static final Color BASECOLOR = Color.WHITE;
        private static final Color GOALCOLOR = new Color(0x995000);

        private final JLabel[][] labels = new JLabel[ROWS][COLS];
        private final Random random = new Random();
        private final JLabel challengeStatus;
        private int curRow = START_ROW;
        private int curCol = START_COL;
        private int goalRow = 0;
        private int goalCol = COLS - 1;
        private int moveCount;
        private boolean reachedGoal;

        MyPanel(JLabel challengeStatus) {
            super(new GridLayout(ROWS, COLS, 1, 1));
            this.challengeStatus = challengeStatus;
            setPreferredSize(new Dimension(COLS * 78 + COLS - 1, ROWS * 78 + ROWS - 1));
            setBackground(LINECOLOR);
            setFocusable(true);

            Font goalFont = new Font(Font.DIALOG, Font.BOLD, 30);
            for (int row = 0; row < ROWS; row++) {
                for (int col = 0; col < COLS; col++) {
                    JLabel label = new JLabel("", JLabel.CENTER);
                    label.setOpaque(true);
                    label.setBackground(BASECOLOR);
                    label.setForeground(GOALCOLOR);
                    label.setFont(goalFont);
                    labels[row][col] = label;
                    add(label);
                }
            }
            startChallenge(goalRow, goalCol);

            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent event) {
                    switch (event.getKeyCode()) {
                        case KeyEvent.VK_LEFT:
                            moveBy(0, -1);
                            break;
                        case KeyEvent.VK_RIGHT:
                            moveBy(0, 1);
                            break;
                        case KeyEvent.VK_UP:
                            moveBy(-1, 0);
                            break;
                        case KeyEvent.VK_DOWN:
                            moveBy(1, 0);
                            break;
                        case KeyEvent.VK_R:
                            chooseNewGoal();
                            break;
                        default:
                            break;
                    }
                }
            });
        }

        private void moveBy(int rowDelta, int colDelta) {
            int nextRow = curRow + rowDelta;
            int nextCol = curCol + colDelta;
            if (nextRow < 0 || nextRow >= ROWS || nextCol < 0 || nextCol >= COLS) {
                return;
            }

            showBlockAt(nextRow, nextCol);
            if (!reachedGoal) {
                moveCount++;
                reachedGoal = curRow == goalRow && curCol == goalCol;
                updateChallengeStatus();
            }
        }

        private void chooseNewGoal() {
            int row;
            int col;
            do {
                row = random.nextInt(ROWS);
                col = random.nextInt(COLS);
            } while ((row == START_ROW && col == START_COL)
                    || (row == goalRow && col == goalCol));
            startChallenge(row, col);
        }

        private void startChallenge(int row, int col) {
            labels[goalRow][goalCol].setText("");
            goalRow = row;
            goalCol = col;
            moveCount = 0;
            reachedGoal = false;
            showBlockAt(START_ROW, START_COL);
            labels[goalRow][goalCol].setText("★");
            updateChallengeStatus();
        }

        private void showBlockAt(int row, int col) {
            JLabel previous = labels[curRow][curCol];
            previous.setBackground(BASECOLOR);
            previous.setForeground(GOALCOLOR);
            curRow = row;
            curCol = col;
            JLabel current = labels[curRow][curCol];
            current.setBackground(BLOCKCOLOR);
            current.setForeground(Color.WHITE);
        }

        private void updateChallengeStatus() {
            int minimum = Math.abs(goalRow - START_ROW) + Math.abs(goalCol - START_COL);
            String result = "최소 " + minimum + "회";
            if (reachedGoal) {
                result = moveCount == minimum ? "최단 경로 성공!" : "목표 도착 (" + result + ")";
            }
            challengeStatus.setText(moveCount + "회 이동 · " + result);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(BlockMovingByKeyFrame::new);
    }
}
