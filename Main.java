import java.awt.*;
import javax.swing.*;

/**
 * Main class
 * Creates the SwingUtilities invoke later
 * Builds the GameBoard maze model and renders it with the GamePanel
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

public class Main {

    // Main method for the program
    public static void main(String[] args) {
        // Run the GUI
        createGUI();
    }

    /*
     * Declares the invokeLater()
     * Sets up the JFrame and GamePanel
     * Builds a sample maze and hands it to the GamePanel
     */
    private static void createGUI() {
        SwingUtilities.invokeLater(() -> {
            // Initialize JFrame
            JFrame frame = new JFrame("Pac-Man");

            // Build the non-GUI maze model (walls '#', floor '.', player 'P')
            GameBoard board = new GameBoard(new String[] {
                    "###################",
                    "#........#........#",
                    "#.##.###.#.###.##.#",
                    "#.................#",
                    "#.##.#.#####.#.##.#",
                    "#....#...#...#....#",
                    "####.###.#.###.####",
                    "#.................#",
                    "#.##.##.#.#.##.##.#",
                    "#....#...P...#....#",
                    "#.##.#.#####.#.##.#",
                    "#.................#",
                    "#.##.###.#.###.##.#",
                    "#........#........#",
                    "###################"
            });

            // Initialize GamePanel to a dark background
            GamePanel panel = new GamePanel(Color.decode("#0a0a14"), board);

            // Set up the frame parameters and make visible
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(800, 600);
            frame.setLocationRelativeTo(null);
            frame.add(panel);
            frame.setVisible(true);

            // Ensure the panel has keyboard focus now that the window is
            // displayable, so arrow keys / WASD reach its KeyListener.
            panel.focusForInput();
        });
    }
}
