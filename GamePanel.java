import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.*;

/**
 * GamePanel class
 * A class that extends JPanel and renders a GameBoard.
 *
 * All maze/movement state lives in the non-GUI GameBoard model; this class is
 * responsible only for:
 *   - painting that model with Graphics2D (blue walls, dark floor)
 *   - rendering the Pac-Man sprite from the provided PNG images, selecting the
 *     frame that matches the player's current facing direction and toggling
 *     between the open and closed mouth frames on each move
 *   - translating keyboard input (arrow keys / WASD) into movePlayer(...) calls
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class GamePanel extends JPanel {
    // A list that contains any extra sprites to be drawn on top
    private final ArrayList<Sprite> sprites;

    // The maze model this panel renders
    private final GameBoard board;

    // Loaded Pac-Man PNG frames, indexed by facing direction then mouth state.
    // Keyed: [direction][mouthOpen] where mouthOpen == true uses the open frame.
    private final Map<GameBoard.Direction, BufferedImage> pacmanOpen;
    private final Map<GameBoard.Direction, BufferedImage> pacmanClosed;

    // The pellet sprite loaded from dot.png (project root). When it cannot be
    // loaded the renderer falls back to a small yellow circle.
    private final BufferedImage dotImage;

    // Tracks which mouth frame (open vs closed) to render on the next draw.
    private boolean mouthOpen;

    /** High-level screen state: title/menu vs. active gameplay. */
    private enum GameState {
        TITLE, PLAYING
    }

    // The current screen state. The program launches on the TITLE screen, so
    // the movement Timer stays stopped (Pac-Man does not move) until the
    // player clicks Start Game.
    private GameState state;

    // The game-loop timer. It is created up front but NOT started until the
    // player leaves the title screen.
    private final Timer timer;

    // The "Start Game" button shown only while on the title screen.
    private final JButton startButton;

    public GamePanel(Color color, GameBoard board) {
        this.board = board;
        this.sprites = new ArrayList<>();
        this.mouthOpen = true;
        this.pacmanOpen = loadFrames(true);
        this.pacmanClosed = loadFrames(false);
        this.dotImage = loadDot();
        this.state = GameState.TITLE;

        setFocusable(true);

        setBackground(color);

        // Translate arrow-key / WASD presses into grid movement.
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                handleKeyPress(e.getKeyCode());
            }
        });
        // Note: requestFocusInWindow() is intentionally NOT called here. The
        // panel is not yet displayable inside the constructor, so a focus
        // request now would silently fail. Focus is acquired in addNotify(),
        // which runs once the panel has been added to a displayable window,
        // and Main also calls requestFocus() after the frame is shown.

        // Game loop: advance the player one tile per tick and toggle the mouth
        // animation whenever a move actually happens. Created here but only
        // started once the player leaves the title screen (see startGame()).
        this.timer = new Timer(170, e -> {
            boolean moved = board.tickPlayer();
            if (moved) {
                this.mouthOpen = !this.mouthOpen;
            }
            repaint();
        });

        // Start Game button. The painted title art is the background; the
        // button is the only child component and is positioned manually in
        // doLayout() so it always sits in the reserved empty band near the
        // bottom of the title screen and never overlaps any drawn text.
        this.startButton = new JButton("Start Game");
        this.startButton.setFocusable(false); // keep WASD/arrow focus on the panel
        this.startButton.setFont(new Font("SansSerif", Font.BOLD, 22));
        this.startButton.setForeground(new Color(12, 12, 30));
        this.startButton.setBackground(new Color(255, 214, 0)); // pac-man yellow
        this.startButton.setOpaque(true);
        this.startButton.setBorderPainted(true);
        this.startButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(160, 125, 0), 2),
                BorderFactory.createEmptyBorder(10, 26, 10, 26)));
        this.startButton.addActionListener(e -> startGame());
        // Null layout: the button's bounds are computed from the panel size in
        // doLayout(), which keeps it aligned with the painted art on every
        // resize.
        setLayout(null);
        add(startButton);
    }

    /**
     * Transitions from the title screen into active gameplay: switches the
     * state, hides the Start button, kicks off the movement Timer, and grabs
     * keyboard focus so WASD/Arrow keys are immediately responsive without the
     * player needing an extra click inside the window.
     */
    private void startGame() {
        this.state = GameState.PLAYING;
        this.startButton.setVisible(false);
        this.timer.start();
        GamePanel.this.requestFocusInWindow();
        repaint();
    }

    /**
     * Called by Swing when this panel is added to a displayable container.
     * We use this hook to grab keyboard focus so the KeyListener starts
     * receiving events as soon as the window is realized.
     */
    @Override
    public void addNotify() {
        super.addNotify();
        requestFocusInWindow();
    }

    /** Public helper so callers (e.g. Main) can explicitly focus the panel. */
    public void focusForInput() {
        requestFocusInWindow();
    }

    /**
     * Lays out the (single) Start Game child component. The button is parked
     * in a horizontal band at about 78% of the panel height &mdash; below the
     * last line of painted title text &mdash; and centered horizontally. Doing
     * this here instead of in a layout manager guarantees the button tracks
     * the painted scene whenever the window is resized, so it can never cover
     * the words above it.
     */
    @Override
    public void doLayout() {
        super.doLayout();
        if (startButton.isVisible()) {
            Dimension pref = startButton.getPreferredSize();
            int bw = Math.max(pref.width, 200);
            int bh = Math.max(pref.height, 54);
            int bx = (getWidth() - bw) / 2;
            int by = (int) (getHeight() * 0.78);
            startButton.setBounds(bx, by, bw, bh);
        }
    }

    /**
     * Loads the four directional Pac-Man PNGs for the requested mouth state.
     *
     * @param open true to load the "_open" frames, false for the "_closed" ones
     * @return a map from each facing direction to its loaded image
     */
    private Map<GameBoard.Direction, BufferedImage> loadFrames(boolean open) {
        Map<GameBoard.Direction, BufferedImage> frames =
                new EnumMap<>(GameBoard.Direction.class);
        for (GameBoard.Direction dir : GameBoard.Direction.values()) {
            if (dir == GameBoard.Direction.NONE) {
                continue; // no sprite for the stopped state
            }
            String suffix = open ? "_open" : "_closed";
            String filename = "pacMan_" + dir.name().toLowerCase() + suffix + ".png";
            try {
                BufferedImage img = ImageIO.read(new File(filename));
                if (img == null) {
                    System.err.println("Could not read image: " + filename);
                }
                frames.put(dir, img);
            } catch (IOException ex) {
                System.err.println("Failed to load Pac-Man sprite: " + filename);
                ex.printStackTrace();
            }
        }
        return frames;
    }

    /**
     * Loads the pellet sprite from dot.png in the project root by filename only.
     *
     * @return the loaded image, or null if it could not be read (the renderer
     *         then falls back to a small yellow circle).
     */
    private BufferedImage loadDot() {
        try {
            BufferedImage img = ImageIO.read(new File("dot.png"));
            if (img == null) {
                System.err.println("Could not read image: dot.png");
            }
            return img;
        } catch (IOException ex) {
            System.err.println("Failed to load pellet sprite: dot.png");
            return null;
        }
    }

    /**
     * Maps a key code to a movement direction and applies it to the board.
     * On every recognized press the mouth frame is toggled (open/closed) and
     * the board is repainted.
     *
     * @param keyCode the KeyEvent code received
     */
    private void handleKeyPress(int keyCode) {
        if (state != GameState.PLAYING) {
            return; // ignore movement keys while on the title screen
        }
        GameBoard.Direction dir = null;

        switch (keyCode) {
            case KeyEvent.VK_UP:
            case KeyEvent.VK_W:
                dir = GameBoard.Direction.UP;
                break;
            case KeyEvent.VK_DOWN:
            case KeyEvent.VK_S:
                dir = GameBoard.Direction.DOWN;
                break;
            case KeyEvent.VK_LEFT:
            case KeyEvent.VK_A:
                dir = GameBoard.Direction.LEFT;
                break;
            case KeyEvent.VK_RIGHT:
            case KeyEvent.VK_D:
                dir = GameBoard.Direction.RIGHT;
                break;
            default:
                break;
        }

        if (dir != null) {
            board.setQueuedDirection(dir);
            repaint();
        }
    }

    // Method to add sprites to the game panel
    public void addSprite(Sprite s) {
        this.sprites.add(s);
    }

    /**
     * Computes the largest integer tile size (in pixels) that allows the
     * whole maze to fit within the current panel, leaving a small margin.
     */
    private int tileSize() {
        int availW = getWidth() - 2;
        int availH = getHeight() - 2;
        int byW = availW / board.getCols();
        int byH = availH / board.getRows();
        int size = Math.min(byW, byH);
        return Math.max(size, 1);
    }

    // Method that draws the board and any sprites every time repaint is called
    protected void paintComponent(Graphics g) {
        // This super call is required!
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        if (state == GameState.TITLE) {
            drawTitleScreen(g2);
            return;
        }

        drawBoard(g2);

        // Loop through sprites and call draw on each
        for (Sprite s : sprites) {
            s.draw(g2, s.getX(), s.getY(), getWidth(), getHeight());
        }
    }

    /**
     * Paints the arcade-style title screen: a deep-space gradient backdrop
     * with a faint starfield, a glowing gradient "PAC-MAN" logo, a decorative
     * chase scene (ghosts pursuing Pac-Man along a pellet trail), the goal and
     * control instructions, and a credited byline.
     *
     * <p>All content is laid out in proportional bands between roughly 20% and
     * 70% of the panel height. The band below ~72% is intentionally kept empty
     * so the Swing Start Game button, which {@link #doLayout()} positions at
     * 78% of the height, never overlaps any painted text.
     */
    private void drawTitleScreen(Graphics2D g2) {
        final Color topBg = new Color(6, 6, 22);
        final Color botBg = new Color(20, 10, 52);
        final Color textColor = new Color(222, 224, 240);
        final Color labelColor = new Color(255, 214, 0);   // pac-man yellow
        final Color creditColor = new Color(97, 237, 255); // arcade cyan

        int w = getWidth();
        int h = getHeight();

        // --- Backdrop: vertical gradient + faint starfield -----------------
        g2.setPaint(new GradientPaint(0f, 0f, topBg, 0f, h, botBg));
        g2.fillRect(0, 0, w, h);
        drawStarfield(g2, w, h);

        // --- Arcade cabinet frame ------------------------------------------
        g2.setColor(new Color(33, 64, 201, 170));
        g2.setStroke(new BasicStroke(3f));
        g2.drawRoundRect(10, 10, Math.max(0, w - 21), Math.max(0, h - 21), 20, 20);

        // --- Glowing title with drop shadow + vertical gradient fill -------
        int titleSize = Math.max(36, Math.min(92, w / 8));
        g2.setFont(new Font("SansSerif", Font.BOLD, titleSize));
        FontMetrics tfm = g2.getFontMetrics();
        int titleBaseline = (int) (h * 0.22);
        g2.setColor(new Color(0, 0, 0, 150));
        drawCenteredString(g2, "PAC-MAN", w / 2 + 4, titleBaseline + 5);
        g2.setPaint(new GradientPaint(0f, titleBaseline - tfm.getAscent(),
                new Color(255, 246, 150), 0f, titleBaseline,
                new Color(255, 164, 0)));
        drawCenteredString(g2, "PAC-MAN", w / 2, titleBaseline);

        // --- Decorative chase scene ----------------------------------------
        drawChaseScene(g2, w, (int) (h * 0.38));

        // --- Goal / controls instructions with bold yellow labels ----------
        int bodySize = Math.max(14, Math.min(20, w / 34));
        g2.setFont(new Font("SansSerif", Font.PLAIN, bodySize));
        drawLabeledLine(g2, "GOAL:", " Eat every pellet to clear the maze.",
                w / 2, (int) (h * 0.54), labelColor, textColor,
                new Font("SansSerif", Font.BOLD, bodySize));
        drawLabeledLine(g2, "CONTROLS:", " WASD or Arrow Keys to move.",
                w / 2, (int) (h * 0.60), labelColor, textColor,
                new Font("SansSerif", Font.BOLD, bodySize));

        // --- Credit byline (stays above the reserved button band) ----------
        g2.setFont(new Font("SansSerif", Font.ITALIC,
                Math.max(14, Math.min(19, w / 38))));
        g2.setColor(creditColor);
        drawCenteredString(g2, "By: Olivia Rutkowski", w / 2, (int) (h * 0.68));

        // The Start Game button is a Swing child drawn in the empty band
        // below this point; nothing is painted past ~0.70 of the height.
    }

    /**
     * Paints a deterministic, faint starfield so the title background has a
     * little depth. The seed is fixed, so the stars never "jump" between
     * repaints.
     */
    private void drawStarfield(Graphics2D g2, int w, int h) {
        java.util.Random rng = new java.util.Random(1980); // Pac-Man's year
        g2.setColor(new Color(255, 255, 255, 28));
        for (int i = 0; i < 70; i++) {
            int sx = rng.nextInt(Math.max(1, w - 4)) + 2;
            int sy = rng.nextInt(Math.max(1, h - 4)) + 2;
            int ss = 1 + rng.nextInt(2);
            g2.fillOval(sx, sy, ss, ss);
        }
    }

    /**
     * Draws the decorative attract-mode chase scene: three ghosts in a row,
     * Pac-Man leading, and a pellet trail stretching off to the right. The
     * scene's sprite size scales with the panel width but is clamped so it
     * never grows into the text bands above or below it.
     */
    private void drawChaseScene(Graphics2D g2, int w, int cy) {
        final int size = Math.max(18, Math.min(38, w / 20));
        final int spacing = (int) (size * 1.7);

        final Color[] ghostColors = {
                new Color(255, 68, 68),    // Blinky (red)
                new Color(255, 168, 206),  // Pinky (pink)
                new Color(84, 255, 255)    // Inky (cyan)
        };

        int totalWidth = spacing * ghostColors.length + size;
        int startX = Math.max(size, w / 2 - totalWidth / 2);

        for (int i = 0; i < ghostColors.length; i++) {
            drawGhost(g2, ghostColors[i], startX + i * spacing + size / 2, cy,
                    size);
        }

        // Pac-Man leads the chase, using the loaded right-facing sprite.
        int pacCx = startX + ghostColors.length * spacing + size / 2;
        BufferedImage img = pacmanOpen.get(GameBoard.Direction.RIGHT);
        if (img != null) {
            g2.drawImage(img, pacCx - size / 2, cy - size / 2, size, size,
                    null);
        } else {
            g2.setColor(new Color(255, 214, 0));
            g2.fillArc(pacCx - size / 2, cy - size / 2, size, size, -40, 280);
        }

        // Pellet trail ahead of Pac-Man, fading toward the right edge.
        int pelletR = Math.max(2, size / 8);
        int px = pacCx + (int) (size * 0.9);
        int gap = (int) (size * 0.75);
        while (px < w - (int) (size * 0.8)) {
            g2.setColor(new Color(255, 224, 130, 220));
            g2.fillOval(px - pelletR, cy - pelletR, pelletR * 2, pelletR * 2);
            px += gap;
        }
    }

    /**
     * Draws a classic cartoon ghost centered at {@code (cx, cy)}: rounded
     * dome head, rectangular body, scalloped skirt, and white eyes with blue
     * pupils looking in the direction of travel (right).
     */
    private void drawGhost(Graphics2D g2, Color color, int cx, int cy,
            int size) {
        final int r = size / 2;
        final int left = cx - r;

        g2.setColor(color);
        // Dome head (top half-circle) plus rectangular body.
        g2.fillArc(left, cy - r, size, size, 0, 180);
        int bodyBottom = cy + (int) (r * 0.7);
        g2.fillRect(left, cy, size, bodyBottom - cy);

        // Scalloped skirt: three downward points along the bottom edge.
        Polygon skirt = new Polygon();
        final int humps = 3;
        final int fw = size / humps;
        skirt.addPoint(left, bodyBottom);
        for (int i = 0; i < humps; i++) {
            int xL = left + i * fw;
            skirt.addPoint(xL + fw / 2, bodyBottom + (int) (r * 0.35));
            skirt.addPoint(xL + fw, bodyBottom);
        }
        g2.fillPolygon(skirt);

        // Eyes: white ovals with pupils shifted to the right.
        int ew = Math.max(4, size / 5);
        int eh = (int) (ew * 1.35);
        int ey = cy - r / 2 - eh / 4;
        g2.setColor(Color.WHITE);
        g2.fillOval(cx - ew - ew / 4, ey, ew, eh);
        g2.fillOval(cx + ew / 4, ey, ew, eh);
        int pw = Math.max(2, ew / 2);
        g2.setColor(new Color(40, 60, 220));
        g2.fillOval(cx - ew + pw, ey + (eh - pw) / 2, pw, pw);
        g2.fillOval(cx + pw, ey + (eh - pw) / 2, pw, pw);
    }

    /**
     * Helper that paints {@code text} horizontally centered at the given
     * baseline {@code y} using the current font/paint of {@code g2}.
     */
    private void drawCenteredString(Graphics2D g2, String text, int cx, int y) {
        FontMetrics fm = g2.getFontMetrics();
        int x = cx - fm.stringWidth(text) / 2;
        g2.drawString(text, x, y);
    }

    /**
     * Paints a single instruction line made of a bold, colored {@code label}
     * immediately followed by a normal-weight {@code value}, with the combined
     * string centered at {@code cx} on baseline {@code y}. The caller sets the
     * value font/paint on {@code g2}; only the label font/color is swapped
     * temporarily.
     */
    private void drawLabeledLine(Graphics2D g2, String label, String value,
            int cx, int y, Color labelColor, Color valueColor,
            Font labelFont) {
        Font valueFont = g2.getFont();
        FontMetrics valueFm = g2.getFontMetrics();
        FontMetrics labelFm = g2.getFontMetrics(labelFont);

        int labelW = labelFm.stringWidth(label);
        int valueW = valueFm.stringWidth(value);
        int x = cx - (labelW + valueW) / 2;

        g2.setFont(labelFont);
        g2.setColor(labelColor);
        g2.drawString(label, x, y);

        x += labelW;
        g2.setFont(valueFont);
        g2.setColor(valueColor);
        g2.drawString(value, x, y);
    }

    /**
     * Paints the maze grid: blue walls, dark floor, and the Pac-Man PNG sprite
     * positioned at the player's row/col.
     */
    private void drawBoard(Graphics2D g2) {
        final int tile = tileSize();

        // Center the maze within the panel
        int boardW = tile * board.getCols();
        int boardH = tile * board.getRows();
        int originX = (getWidth() - boardW) / 2;
        int originY = (getHeight() - boardH) / 2;

        final Color wallColor = new Color(33, 64, 201);   // blue
        final Color floorColor = new Color(18, 18, 30);   // dark

        for (int r = 0; r < board.getRows(); r++) {
            for (int c = 0; c < board.getCols(); c++) {
                int x = originX + c * tile;
                int y = originY + r * tile;

                if (board.isWall(r, c)) {
                    g2.setColor(wallColor);
                } else {
                    g2.setColor(floorColor);
                }
                g2.fillRect(x, y, tile, tile);

                // Draw a classic pellet on every 'o' tile, centered inside the
                // tile and scaled down so it reads as a small dot rather than
                // filling the whole square.
                if (board.isPellet(r, c)) {
                    drawPellet(g2, x, y, tile);
                }
            }
        }

        // Draw Pac-Man on top, at the player's current position.
        int px = originX + board.getPlayerCol() * tile;
        int py = originY + board.getPlayerRow() * tile;
        drawPacman(g2, px, py, tile);

        // HUD: the running score along the top of the screen during gameplay.
        drawScore(g2);
    }

    /**
     * Draws a single pellet centered within the given tile rectangle. Uses
     * dot.png when available (scaled to about a third of the tile so it looks
     * like a classic Pac-Man dot); otherwise falls back to a small yellow
     * circle.
     */
    private void drawPellet(Graphics2D g2, int x, int y, int tile) {
        final int dotSize = Math.max(2, (int) Math.round(tile * 0.32));
        final int offset = (tile - dotSize) / 2;
        final int dx = x + offset;
        final int dy = y + offset;

        if (dotImage != null) {
            g2.drawImage(dotImage, dx, dy, dotSize, dotSize, null);
        } else {
            // Fallback so pellets stay visible if dot.png is missing.
            g2.setColor(new Color(255, 214, 0));
            g2.fillOval(dx, dy, dotSize, dotSize);
        }
    }

    /**
     * Paints the {@code Score: <score>} counter near the top-left of the panel
     * during gameplay, with a subtle dark outline for legibility over the maze.
     */
    private void drawScore(Graphics2D g2) {
        final Font scoreFont = new Font("SansSerif", Font.BOLD,
                Math.max(16, Math.min(28, getWidth() / 30)));
        g2.setFont(scoreFont);
        FontMetrics fm = g2.getFontMetrics();

        final String text = "Score: " + board.getScore();
        final int tx = 14;
        final int ty = fm.getAscent() + 10;

        g2.setColor(new Color(0, 0, 0, 180));
        g2.drawString(text, tx + 1, ty + 1);
        g2.setColor(new Color(255, 214, 0));
        g2.drawString(text, tx, ty);
    }

    /**
     * Draws the Pac-Man PNG that matches the player's current facing direction
     * and mouth state, scaled to fit the given tile rectangle. Falls back to a
     * yellow arc if the image could not be loaded.
     */
    private void drawPacman(Graphics2D g2, int x, int y, int tile) {
        Map<GameBoard.Direction, BufferedImage> set =
                mouthOpen ? pacmanOpen : pacmanClosed;
        GameBoard.Direction facing = board.getFacingDirection();
        if (facing == GameBoard.Direction.NONE) {
            facing = GameBoard.Direction.RIGHT; // default visual when stopped
        }
        BufferedImage img = set.get(facing);

        final int diameter = (int) Math.round(tile * 0.9);
        final int offset = (tile - diameter) / 2;
        final int dX = x + offset;
        final int dY = y + offset;

        if (img != null) {
            g2.drawImage(img, dX, dY, diameter, diameter, null);
        } else {
            // Fallback so the player stays visible if a PNG is missing.
            g2.setColor(new Color(255, 214, 0));
            g2.fillArc(dX, dY, diameter, diameter, -45, 270);
        }
    }

}
