/**
 * GameBoard class
 * A pure-logic (non-GUI) model of the Pac-Man maze.
 *
 * The maze is stored as a 2D char grid where:
 *   '#' = wall
 *   '.' = empty floor
 *   'P' = the player's starting row/col
 *
 * This class intentionally has no dependency on Swing/AWT so that it can
 * be unit-tested independently of any rendering code.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */
class GameBoard {

    /** Direction enum representing the four cardinal movement directions plus a stopped state. */
    public enum Direction {
        NONE, UP, DOWN, LEFT, RIGHT
    }

    /** Marker characters used by the maze grid. */
    static final char WALL = '#';
    static final char FLOOR = '.';
    static final char PLAYER = 'P';
    static final char PELLET = 'o';

    /** Points awarded for eating a single pellet. */
    static final int PELLET_POINTS = 10;

    // The underlying maze grid (rows x cols)
    private final char[][] grid;

    // Number of rows and columns in the maze
    private final int rows;
    private final int cols;

    // The running score and the number of uneaten pellets remaining.
    // score starts at 0; remainingPellets is counted when the grid loads.
    private int score;
    private int remainingPellets;

    // The player's current row and column, located by scanning for 'P'
    private int playerRow;
    private int playerCol;

    // The direction the player is currently moving/facing
    private Direction currentDirection;

    // The direction the player has queued (from the most recent key press)
    private Direction queuedDirection;

    /**
     * Builds a GameBoard from the supplied maze rows. Each row string must
     * contain only the characters '#', '.' and 'P', and every row must have
     * the same length. Exactly one 'P' is expected.
     *
     * @param rows the maze described as an array of equal-length strings
     * @throws IllegalArgumentException if the maze is empty, ragged, or
     *                                  contains invalid characters
     */
    public GameBoard(String[] rows) {
        if (rows == null || rows.length == 0) {
            throw new IllegalArgumentException("Maze must have at least one row");
        }

        this.rows = rows.length;
        this.cols = rows[0].length();
        if (this.cols == 0) {
            throw new IllegalArgumentException("Maze rows must not be empty");
        }

        this.grid = new char[this.rows][this.cols];
        this.playerRow = -1;
        this.playerCol = -1;
        this.currentDirection = Direction.NONE;
        this.queuedDirection = Direction.NONE;
        this.score = 0;
        this.remainingPellets = 0;
        int playerCount = 0;

        for (int r = 0; r < this.rows; r++) {
            String row = rows[r];
            if (row == null || row.length() != this.cols) {
                throw new IllegalArgumentException(
                        "All maze rows must be the same length (row " + r + ")");
            }
            for (int c = 0; c < this.cols; c++) {
                char cell = row.charAt(c);
                if (cell != WALL && cell != FLOOR && cell != PLAYER && cell != PELLET) {
                    throw new IllegalArgumentException(
                            "Invalid maze character '" + cell + "' at (" + r + "," + c + ")");
                }
                grid[r][c] = cell;
                if (cell == PLAYER) {
                    playerCount++;
                    playerRow = r;
                    playerCol = c;
                    // Normalize the starting position to floor in the grid;
                    // the player's location is tracked separately.
                    grid[r][c] = FLOOR;
                }
            }
        }

        if (playerCount != 1) {
            throw new IllegalArgumentException(
                    "Maze must contain exactly one player 'P' (found " + playerCount + ")");
        }

        // Populate classic Pac-Man pellets: every open floor tile receives a
        // pellet 'o' EXCEPT the player's starting tile. Empty '.' floor tiles
        // are converted to pellets here; tiles already marked 'o' in the maze
        // definition are left as-is. remainingPellets is counted from the
        // resulting grid.
        for (int r = 0; r < this.rows; r++) {
            for (int c = 0; c < this.cols; c++) {
                // The player's starting tile is intentionally left as empty
                // floor (no pellet), per the classic layout rule.
                if (r == playerRow && c == playerCol) {
                    grid[r][c] = FLOOR;
                    continue;
                }
                if (grid[r][c] == FLOOR) {
                    grid[r][c] = PELLET;
                }
                if (grid[r][c] == PELLET) {
                    remainingPellets++;
                }
            }
        }
    }

    /** @return the number of rows in the maze. */
    public int getRows() {
        return rows;
    }

    /** @return the number of columns in the maze. */
    public int getCols() {
        return cols;
    }

    /** @return the starting row of the player. */
    public int getPlayerRow() {
        return playerRow;
    }

    /** @return the starting column of the player. */
    public int getPlayerCol() {
        return playerCol;
    }

    /**
     * Returns the character at the given grid position.
     *
     * @param r the row index
     * @param c the column index
     * @return WALL or FLOOR at that cell
     * @throws IndexOutOfBoundsException if the position is outside the maze
     */
    public char getCell(int r, int c) {
        if (r < 0 || r >= rows || c < 0 || c >= cols) {
            throw new IndexOutOfBoundsException(
                    "Position (" + r + "," + c + ") is outside the maze");
        }
        return grid[r][c];
    }

    /**
     * Convenience check for wall lookups used by rendering and tests.
     *
     * @param r the row index
     * @param c the column index
     * @return true if the cell is a wall
     */
    public boolean isWall(int r, int c) {
        return getCell(r, c) == WALL;
    }

    /**
     * Convenience check for pellet lookups used by rendering and tests.
     *
     * @param r the row index
     * @param c the column index
     * @return true if the cell currently contains an uneaten pellet
     */
    public boolean isPellet(int r, int c) {
        return getCell(r, c) == PELLET;
    }

    /** @return the direction the player is currently facing. */
    public Direction getFacingDirection() {
        return currentDirection;
    }

    /** @return the direction the player is currently moving. */
    public Direction getCurrentDirection() {
        return currentDirection;
    }

    /** @return the direction the player has queued from the most recent key press. */
    public Direction getQueuedDirection() {
        return queuedDirection;
    }

    /**
     * Stores a desired direction from the most recent key press. The queued
     * direction is considered by {@link #tickPlayer()} on the next tick: if the
     * tile in that direction is open, the player turns to face it and moves.
     *
     * @param dir the direction requested by the player
     */
    public void setQueuedDirection(Direction dir) {
        this.queuedDirection = dir;
    }

    /**
     * Advances the player by one tile, simulating one step of the game loop.
     *
     * Resolution order:
     *   1. If the queued direction is not {@link Direction#NONE} and the tile in
     *      that direction is open (in bounds and not a wall), switch the current
     *      direction to the queued direction and move into that tile.
     *   2. Otherwise, if the current direction is not {@link Direction#NONE} and
     *      the tile ahead is open, move one tile in the current direction.
     *   3. Otherwise (both blocked or NONE), stay put.
     *
     * @return true if the player actually moved to a new tile; false if it
     *         stayed put this tick
     */
    public boolean tickPlayer() {
        if (queuedDirection != Direction.NONE && isOpen(playerRow, playerCol, queuedDirection)) {
            this.currentDirection = queuedDirection;
        }

        if (currentDirection == Direction.NONE) {
            return false;
        }

        int targetRow = playerRow;
        int targetCol = playerCol;
        switch (currentDirection) {
            case UP:
                targetRow--;
                break;
            case DOWN:
                targetRow++;
                break;
            case LEFT:
                targetCol--;
                break;
            case RIGHT:
                targetCol++;
                break;
            default:
                break;
        }

        if (targetRow < 0 || targetRow >= rows || targetCol < 0 || targetCol >= cols) {
            return false;
        }
        if (grid[targetRow][targetCol] == WALL) {
            return false;
        }

        this.playerRow = targetRow;
        this.playerCol = targetCol;
        eatPelletAt(targetRow, targetCol);
        return true;
    }

    /**
     * If the tile at (r, c) holds a pellet, consume it: replace the pellet with
     * empty floor, add {@link #PELLET_POINTS} to the score, and decrement the
     * remaining pellet count. No-op when the tile does not contain a pellet.
     */
    private void eatPelletAt(int r, int c) {
        if (grid[r][c] == PELLET) {
            grid[r][c] = FLOOR;
            this.score += PELLET_POINTS;
            this.remainingPellets--;
        }
    }

    /**
     * Returns true when the tile one step from (r, c) in the given direction is
     * inside the maze bounds and is not a wall.
     */
    private boolean isOpen(int r, int c, Direction dir) {
        int targetRow = r;
        int targetCol = c;
        switch (dir) {
            case UP:
                targetRow--;
                break;
            case DOWN:
                targetRow++;
                break;
            case LEFT:
                targetCol--;
                break;
            case RIGHT:
                targetCol++;
                break;
            default:
                return false;
        }
        if (targetRow < 0 || targetRow >= rows || targetCol < 0 || targetCol >= cols) {
            return false;
        }
        return grid[targetRow][targetCol] != WALL;
    }

    /**
     * Moves the player one tile in the given direction.
     *
     * The player's facing direction is always updated to {@code dir}. The
     * player's row/col are only changed when the target tile is inside the
     * maze bounds and is not a wall. If the target tile is a wall or is out
     * of bounds, the facing direction still updates but the position stays
     * the same.
     *
     * @param dir the direction to move
     * @return true if the player actually moved to a new tile; false if the
     *         target tile was a wall or out of bounds
     */
    public boolean movePlayer(Direction dir) {
        this.currentDirection = dir;

        int targetRow = playerRow;
        int targetCol = playerCol;

        switch (dir) {
            case UP:
                targetRow--;
                break;
            case DOWN:
                targetRow++;
                break;
            case LEFT:
                targetCol--;
                break;
            case RIGHT:
                targetCol++;
                break;
            default:
                break;
        }

        // Out-of-bounds check
        if (targetRow < 0 || targetRow >= rows || targetCol < 0 || targetCol >= cols) {
            return false;
        }

        // Wall check
        if (grid[targetRow][targetCol] == WALL) {
            return false;
        }

        // Target tile is open -> move
        this.playerRow = targetRow;
        this.playerCol = targetCol;
        eatPelletAt(targetRow, targetCol);
        return true;
    }

    /** @return the current score. */
    public int getScore() {
        return score;
    }

    /** @return the number of pellets that have not yet been eaten. */
    public int getRemainingPellets() {
        return remainingPellets;
    }

    /** @return true when every pellet has been eaten (remainingPellets == 0). */
    public boolean areAllPelletsEaten() {
        return remainingPellets == 0;
    }
}
