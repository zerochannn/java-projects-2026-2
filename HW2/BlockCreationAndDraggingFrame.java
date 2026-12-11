import java.awt.Color;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuBar;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.Timer;
import javax.swing.SwingUtilities;

public class BlockCreationAndDraggingFrame extends JFrame {
    public BlockCreationAndDraggingFrame() {
        super("블록 생성 및 드래깅 배치");
        setSize(400, 400);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        MyPanel contentPane = new MyPanel();
        setContentPane(contentPane);
        // 버튼은 블록이 움직이는 패널 밖에 둔다.
        JMenuBar bar = new JMenuBar();
        bar.add(contentPane.shuffleButton);
        bar.add(contentPane.motionButton);
        bar.add(new JLabel("  Shift+드래그: 격자 정렬"));
        setJMenuBar(bar);
        setVisible(true);

        contentPane.setFocusable(true);
        contentPane.requestFocus();
    }

    // 실행 취소 시 위치와 격자 정렬 여부를 함께 복원한다.
    private static class Move {
        final JLabel block;
        final Point start;
        final boolean wasSnapped;

        Move(JLabel block, Point start, boolean wasSnapped) {
            this.block = block;
            this.start = start;
            this.wasSnapped = wasSnapped;
        }
    }

    class MyPanel extends JPanel {
        private static final int GRID = 20;
        private MyMouse ml = new MyMouse();
        private final Set<JLabel> snapped = new LinkedHashSet<>();
        private final Deque<List<Move>> moves = new ArrayDeque<>();
        private final JButton shuffleButton = new JButton("정렬 블록 무작위 재배치");
        private final JToggleButton motionButton = new JToggleButton("자동 이동");
        private final Map<JLabel, Point> velocities = new LinkedHashMap<>();
        private final Timer motionTimer = new Timer(16, e -> advanceBlocks());
        private boolean showGrid;

        public MyPanel() {
            setLayout(null);
            motionButton.addActionListener(e -> {
                if (motionButton.isSelected())
                    motionTimer.start();
                else
                    motionTimer.stop();
                requestFocusInWindow();
            });
            shuffleButton.setEnabled(false);
            shuffleButton.addActionListener(e -> {
                shuffleBlocks();
                requestFocusInWindow();
            });
            this.addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_Z
                            && (e.isControlDown() || e.isMetaDown())) {
                        if (ml.pressedP == null && !moves.isEmpty()) {
                            for (Move last : moves.pop()) {
                                last.block.setLocation(last.start);
                                setSnapped(last.block, last.wasSnapped);
                            }
                        }
                        return;
                    }
                    if (e.getKeyChar() != 'm')
                        return;

                    JLabel la = new JLabel();
                    la.setSize(80, 80);
                    la.setLocation(100, 100);
                    la.setOpaque(true);
                    int r = (int)(Math.random()*256);
                    int g = (int)(Math.random()*256);
                    int b = (int)(Math.random()*256);
                    la.setBackground(new Color(r, g, b));
                    la.addMouseListener(ml);
                    la.addMouseMotionListener(ml);

                    // 같은 자리에서 만든 블록들이 네 대각선 방향으로 흩어진다.
                    int index = velocities.size();
                    int speed = ThreadLocalRandom.current().nextInt(2, 5);
                    int dx = index % 2 == 0 ? speed : -speed;
                    int dy = (index / 2) % 2 == 0 ? speed : -speed;
                    velocities.put(la, new Point(dx, dy));

                    MyPanel.this.add(la);
                    MyPanel.this.setComponentZOrder(la, 0);
                    MyPanel.this.repaint();
                }
            });
        }

        private void advanceBlocks() {
            velocities.forEach((block, velocity) -> {
                if (block == ml.heldBlock)
                    return;

                int maxX = Math.max(0, getWidth() - block.getWidth());
                int maxY = Math.max(0, getHeight() - block.getHeight());
                int x = block.getX() + velocity.x;
                int y = block.getY() + velocity.y;

                // 벽에 닿은 축만 반전한다. 모서리에서는 두 축이 함께 반전된다.
                if (x <= 0) velocity.x = Math.abs(velocity.x);
                else if (x >= maxX) velocity.x = -Math.abs(velocity.x);
                if (y <= 0) velocity.y = Math.abs(velocity.y);
                else if (y >= maxY) velocity.y = -Math.abs(velocity.y);

                block.setLocation(Math.max(0, Math.min(x, maxX)),
                        Math.max(0, Math.min(y, maxY)));
            });
        }

        @Override
        public void removeNotify() {
            motionTimer.stop();
            motionButton.setSelected(false);
            super.removeNotify();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (!showGrid)
                return;
            g.setColor(new Color(185, 185, 185));
            for (int x = 0; x < getWidth(); x += GRID)
                g.drawLine(x, 0, x, getHeight());
            for (int y = 0; y < getHeight(); y += GRID)
                g.drawLine(0, y, getWidth(), y);
        }

        private void setSnapped(JLabel block, boolean aligned) {
            if (aligned)
                snapped.add(block);
            else
                snapped.remove(block);
            shuffleButton.setEnabled(!snapped.isEmpty());
        }

        private int snapCoordinate(int value, int available) {
            int lastGridPoint = Math.max(0, available) / GRID * GRID;
            int nearest = Math.round(value / (float)GRID) * GRID;
            return Math.max(0, Math.min(nearest, lastGridPoint));
        }

        private void shuffleBlocks() {
            if (snapped.isEmpty() || ml.pressedP != null)
                return;
            List<Move> previous = new ArrayList<>();
            ThreadLocalRandom random = ThreadLocalRandom.current();
            for (JLabel block : snapped) {
                previous.add(new Move(block, block.getLocation(), true));
                int maxX = Math.max(0, getWidth() - block.getWidth());
                int maxY = Math.max(0, getHeight() - block.getHeight());
                int x = random.nextInt(maxX + 1);
                int y = random.nextInt(maxY + 1);
                if (x == block.getX() && y == block.getY()) {
                    if (maxX > 0) x = (x + 1) % (maxX + 1);
                    else if (maxY > 0) y = (y + 1) % (maxY + 1);
                }
                block.setLocation(x, y);
            }
            moves.push(previous); // 버튼 한 번의 이동을 한꺼번에 취소
        }

        class MyMouse extends MouseAdapter {
            private Point pressedP = null;
            private JLabel heldBlock;
            private Point startLocation;
            private boolean dragged;

            @Override
            public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e))
                    return;
                pressedP = e.getPoint(); // 블록 안에서 마우스로 잡은 지점
                JLabel la = (JLabel)e.getSource();
                heldBlock = la;
                startLocation = la.getLocation(); // 패널 기준의 복원 위치
                dragged = false;
                setComponentZOrder(la, 0);
                MyPanel.this.requestFocusInWindow();
                MyPanel.this.repaint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (pressedP == null)
                    return;
                Point draggedP = e.getPoint();
                int distX = draggedP.x - pressedP.x;
                int distY = draggedP.y - pressedP.y;
                JLabel la = (JLabel)e.getSource();
                la.setLocation(la.getX() + distX, la.getY() + distY);
                // PDF의 기본 이동 계산 후 Shift 드래그에만 격자를 적용한다.
                dragged = true;
                if (e.isShiftDown()) {
                    la.setLocation(snapCoordinate(la.getX(), getWidth() - la.getWidth()),
                            snapCoordinate(la.getY(), getHeight() - la.getHeight()));
                }
                if (showGrid != e.isShiftDown()) {
                    showGrid = e.isShiftDown();
                    MyPanel.this.repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e) || pressedP == null)
                    return;
                JLabel la = (JLabel)e.getSource();
                if (dragged) {
                    // 마지막 마우스 이동 후 Shift 상태가 바뀐 경우도 반영한다.
                    if (e.isShiftDown() != showGrid)
                        mouseDragged(e);
                    boolean wasSnapped = snapped.contains(la);
                    if (!startLocation.equals(la.getLocation()) || wasSnapped != showGrid) {
                        moves.push(Collections.singletonList(new Move(la, startLocation, wasSnapped)));
                        setSnapped(la, showGrid);
                    }
                }
                showGrid = false;
                MyPanel.this.repaint();
                pressedP = null;
                heldBlock = null;
                startLocation = null;
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new BlockCreationAndDraggingFrame();
        });
    }
}
