import java.awt.Color;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;
import javax.swing.AbstractAction;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

public class BlockMover extends JPanel {
    private static final int BLOCK_SIZE = 80;
    private final Random random = new Random();
    private final Deque<Move> moves = new ArrayDeque<>();

    private static class Move {
        final JLabel block;
        final Point start;

        Move(JLabel block, Point start) {
            this.block = block;
            this.start = start;
        }
    }

    public BlockMover() {
        setLayout(null);
        setPreferredSize(new Dimension(400, 380));
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke('m'), "addBlock");
        getActionMap().put("addBlock", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                addBlock();
            }
        });
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK), "undoMove");
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK), "undoMove");
        getActionMap().put("undoMove", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                Move last = moves.pollFirst();
                if (last != null) {
                    last.block.setLocation(last.start);
                }
            }
        });
    }

    private void addBlock() {
        JLabel block = new JLabel();
        block.setOpaque(true);
        block.setBackground(new Color(random.nextInt(256), random.nextInt(256), random.nextInt(256)));
        block.setBounds(100, 100, BLOCK_SIZE, BLOCK_SIZE);

        MouseAdapter drag = new MouseAdapter() {
            private Point grabPoint;
            private Point startLocation;

            @Override
            public void mousePressed(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event)) {
                    grabPoint = event.getPoint();
                    startLocation = block.getLocation();
                    getActionMap().get("undoMove").setEnabled(false);
                    setComponentZOrder(block, 0);
                    repaint();
                }
            }

            @Override
            public void mouseDragged(MouseEvent event) {
                if (grabPoint != null) {
                    // 처음 잡은 지점이 계속 마우스 포인터 아래에 오도록 이동한다.
                    Point cursor = SwingUtilities.convertPoint(block, event.getPoint(), BlockMover.this);
                    block.setLocation(cursor.x - grabPoint.x, cursor.y - grabPoint.y);
                }
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event) && grabPoint != null) {
                    // 드래그가 끝났을 때만 기록하여 마우스 이동 전체를 한 번에 취소한다.
                    if (!block.getLocation().equals(startLocation)) {
                        moves.push(new Move(block, startLocation));
                    }
                    grabPoint = null;
                    getActionMap().get("undoMove").setEnabled(true);
                }
            }
        };
        block.addMouseListener(drag);
        block.addMouseMotionListener(drag);
        add(block, 0);
        revalidate();
        repaint();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("블록 생성 및 드래깅 배치");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new BlockMover());
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
