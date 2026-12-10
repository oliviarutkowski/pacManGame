# DECISIONS.md — CS 180 Project 5: Pac-Man

**Name:** Olivia Rutkowski

**Twist (one sentence):** Fruit power-ups: three kinds of fruit appear in the maze, and each gives a different timed effect (Apple = speed boost, Strawberry = freezes the ghosts, Orange = double points).

**Why it's the right size:** It changes how the game is played, because the player has to decide when to go for a fruit and how to use its effect (outrun, freeze, or score).

---

## Decomposition

| # | Step | Oracle |
|---|------|--------|
| 1 | Maze from the GameBoard grid (walls, pellets) | eyes |
| 2 | Player Pac Man movement, walls block, stays in bounds | test + eyes |
| 3 | Pellets, score, and score count | test + eyes |
| 4 | Title screen (name, goal, controls, start) | eyes |
| 5 | Lives + Orange ghost (random turns at intersections) + collision + lose condition | test + eyes |
| 6 | Win condition, win/lose screens, restart resets everything | test + run |
| 7 | Second opponent kind: Pink ghost (walks back and forth along a corridor) | test + eyes |
| 8 | Third kind of thing: warp tunnels (leave one edge, appear on the other) | test + eyes |
| 9 | Levels 2 and 3 (new layouts, faster ghosts) + N key to skip a level | run + eyes |
| 10 | Sprites and animation (chomping Pac-Man that turns to face travel direction, ghost animation) | eyes |
| 11 | Twist, part 1: Power Ups (three effects with timers: speed, freeze ghosts, double points). Logic created in PowerUpManager | test |
| 12 | Twist, part 2: Twist implemented into game: Fruit pickups placed in the maze, wired to the board, ghosts, and score; active effect shown | test + eyes |
| 13 | README, run the exact javac / java -jar commands from the handout | run |

---

## Tour for the grader

| Requirement | Where to see it |
|---|---|
| Title screen | Shown on launch: game name, goal, controls. Press “Start Game” button to start. |
| Win and lose | Lose: run out of all 3 lives to ghosts. Win: eat every pellet on level 3. Each has its own screen. |
| Restart | Press Enter on the win or lose screen to start a fresh game. |
| Status on screen | Score, lives, and level are shown in a bar above the maze at all times. |
| Player + controls | Arrow keys / WASD. Pac-Man cannot enter walls or leave the maze. |
| Two kinds of opponents | Pink and Orange Ghost. Pink walks back and forth along a wall. Orange does random turns. Both appear from level 1. |
| Three kinds of things | Walls block. Pellets add 10 points. Warp tunnels on the left and right edges teleport you to the other side. |
| Three stages | Levels 1 to 3, with new mazes and faster ghosts. Press N to skip to the next level. |
| Animation | Pac-Man chomps (open/closed mouth frames) and turns to face the direction it moves. Ghosts have a sprite |
| Twist | Fruit power-ups appear in the maze: Apple = speed boost, Strawberry = freezes the ghosts, Orange = double points. The active effect and its timer are shown. |

---

## Entries

---

## Art & Asset Sources

| File(s) | Source | License |
|---|---|---|
| `pacMan_up_open.png`, `pacMan_up_closed.png`, `pacMan_down_open.png`, `pacMan_down_closed.png`, `pacMan_left_open.png`, `pacMan_left_closed.png`, `pacMan_right_open.png`, `pacMan_right_closed.png`, `dot.png` | "Pacman Game Art" by Pixelaholic on itch.io: https://pixelaholic.itch.io/pac-man-game-art | Free for personal/commercial use; attribution optional |
