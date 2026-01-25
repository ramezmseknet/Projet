Your game must implement the following mechanics:

Walls and Paths
The game world is designed as a maze, consisting of traversable paths and walls. Each maze has exactly one entrance and at least one, potentially multiple exits. The exit points are exclusively situated on the outer border of the maze, which is otherwise completely enclosed by walls without any gaps. The entrance can be anywhere in or on the border of the maze. When playing the game, it's crucial that the entrance and exit are clearly distinguishable from the walls and each other. The entrance should be uniquely identifiable, as should the exit, but in a distinct manner.
In this context, paths refer to the free space within the maze. The density of the maze can vary significantly, ranging from sparse layouts with abundant open space and fewer walls, to dense configurations characterized by numerous walls and limited walkable paths.

Story
Provide a background story of your game. Use your imagination and make your maze run game more interesting to play. For this, you will customize backgrounds, wallpapers, characters, sounds, and more. But everything related to the story behind your game. Creativity is a crucial aspect of grading.

Character
The main character must be able to move through the maze in four directions (up, down, left, right). Generally, the character can only walk in free spaces; they cannot walk through walls. The character must have a number of lives and must be able to run when you press the Shift key + any arrow key. If the character loses all their lives before opening and reaching the exit (see below), it's game over. The character must react to the environment with special VFX and sound, e.g., the enemy damages the character and becomes red for a second.

Obstacles
The maze contains at least three kinds of obstacles. Essentially, an obstacle is an additional object on an otherwise free path within the maze that causes the character to lose a life when contact occurs. Like the character, obstacles can only exist within free paths and cannot pass through walls.
The two specific kinds of obstacles are:

Traps: Obstacles with a fixed position within the maze.
Enemies: Obstacles that are dynamic. This means their position within the maze changes regularly in short intervals. For minimal requirements, they must move randomly and intelligently (see below) throughout the maze, but never leave it. Each enemy type must use a unique behavior (e.g.,Patrol, Attack, Evade, Retreat) depending on the situation.
Pathfinding & Steering: Implement simple pathfinding or steering behaviors (Example: A* over a grid) so that kamikaze or smart enemies avoid walls/traps and coordinate attacks.
The third obstacle must be something ingenious. Use your imagination and experience in videogames.
Keys
The ultimate goal for the main character is to exit the maze. However, to open the exit, they must have collected a key. There will be at least one, but potentially multiple keys in each maze. The character must collect at least one key to use the exit of the maze. Attempting to exit without the key should result in the path being blocked (think: the exit behaves like a wall until you have a key).

HUD
The game must have at least a small, basic HUD that is visible to the player at all times while navigating the maze. It must at least display the following information:

The amount of lives remaining.
Whether a key has been collected.
The arrow that indicates the exit from the maze (or can be attached to the player's character).
Be creative with the HUD.
Game Menu and Settings
There must be a game menu displayed at the launch of the game and any time a player presses the Esc key during gameplay. If a player presses Esc to access the menu, the game itself must be paused (i.e., the main characters and all enemies stop moving). Additionally, the background music should stop or switch. In this menu, players must at least be able to:

Continue the game (if coming from Esc).
Load a new map file and start a new game.
Exit the game.
Custom Key Bindings:
Create a settings menu that allows players to remap controls.
Bindings are saved in a JSON or other file and applied on game startup.
ALL UI and MENUS must be libGDX based (see below). No JavaFX or something.
Interactive elements
The players must get a score in the end, e.g., based on time playing.
There must be collectable lives, e.g., hearts on the ground.
There must be collectable power-ups (faster running, shield, etc).).
Victory and Game Over
If the player can leave the maze without losing all lives, they achieve a victory. In this case, display that the user has won, and stop the gameplay.
If the player loses all lives, the game is over. In this case, display that the game is over, and stop the gameplay.
In both cases, allow to go back to the main menu.

Advanced Game Systems
Save System with Serialization
Save and load the full game state (player stats, current level, inventory, shop purchases) to a binary or JSON file.
Procedural Generation (Endless/Survival mode)
Waves and enemy patterns are generated procedurally using random seeds.
Difficulty scales exponentially based on time and player performance.
Achievements System
Create an “Achievement Manager” that tracks milestones from an external file.
The game fires events (e.g., when an enemy is killed), and the manager listens and unlocks achievements.
In-Game Developer Console
Allows the player to enter console commands (to issue items, change stats, etc.).
Store variables in a HashMap and apply changes dynamically.
Leaderboards
Implement a system to submit player scores (time, score, etc.) from the endless/survival mode to a database.
Add a menu screen to view local high scores.
Character Progression & Skill Tree
Allow the player to gain experience points (e.g., from defeating enemies or completing mazes).
Implement a simple skill tree where players can spend points to unlock permanent upgrades (e.g., +1 life, faster run speed, reduced incoming damage).
Technical Requirements

Maze files
Your program must be able to run any arbitrary maze stored in a Java properties file. You can create a maze file manually or implement a random generator, but make sure that the actual maze file is created, so that all rooms are accessible and the game elements are reasonably placed. All levels that exist in the map folder should be accessible in the game menu. Your program should read the file and start the game based on the maze defined in this file.
Properties files are a very simple way to store data in files in Java. Essentially, they just store key-value pairs of Strings; think of it as a Map<String, String>. In our maze files, the key specifies the x and y coordinates, separated by a comma, for example: 5,6.
The value specifies the type of the object at the given coordinates. The following types exist (you can create your own object types):

Value | Type
-------------------
0     | Wall
1     | Entry point
2     | Exit
3     | Trap (static obstacle)
4     | Enemy (dynamic obstacle)
5     | Key
The coordinate system starts at the bottom left with 0,0. x coordinates extend to the right, and y coordinates go upwards.
Check out one of the files in the maps directory to get an idea.

Graphics
Your game must be a 2D game based on libGDX with a top-down view. Each object must be rendered as a 2D sprite at their respective coordinates as specified by the map file. Ensure to use proper, open-source 2D assets (images) to render the different object types. We recommend using simple 16x16 pixel graphics. Recommended sources include Kenney or OpenGameArt.
We provide you with a skeleton for such a game, so you don't have to start from scratch.

Viewport
Different computers have different screen sizes. Some players may want to play your game on a very large screen or maybe in a very small window.
Therefore, please make sure to fulfill the following important requirements:

The maze may be larger than the screen.
Implement a camera movement mechanism that ensures that the player character is always visible within at least the middle 80% of the screen horizontally and vertically during gameplay.
If the window is resized, ensure to readjust the camera position to adhere to this rule as well.
Your game must adapt to different sizes of your program window.
Your game must allow the user to zoom the camera in and out.
Music and Sounds
Include music and sound effects in your game. Use the Music and Sound classes of libGDX to achieve this. There is an example of playing music in the template.
Ensure to balance the volume of music and sound effects. Choose royalty-free tracks and effects, for example from OpenGameArt.

Background Music
Gameplay: Loop a background track during gameplay, matching the game's intensity and theme (story).
Menu: Play a different, calmer track for the game menu.
Sound Effects
Play sound effects if something happens to make the experience more immersive. Play proper sound effects at least for the following events:

Life lost
Key collected
Victory
Game over
and more...
Code Structure
Implement your game in an object-oriented manner using concepts presented in the lecture.
The different object types like wall, entry, exit, trap, and enemy should be dedicated classes, inheriting from at least one common superclass, such as a GameObject that contains shared functionality and properties.
Avoid code duplication using inheritance, delegation, and proper usage of method extraction.
Your code must be clear, no commented code should be present in the final version of the program; all code should be formatted according to the Java standards.
Do not copy from other teams. We will conduct a plagiarism check among teams (even from previous years and other campuses).
Documentation
Your code must be documented properly. Document each class and each method with proper [JavaDoc](https://www.baeldung.com/javadoc)!
Create a README file that documents your project structure so a reviewer can easily understand:
Your code structure - how is everything organized, what does the class hierarchy look like?
Include UML class diagrams. You can use Apollon or any other tool.
How to run and use your game?
Rules for and description of game mechanics that go beyond the minimal requirements.
Checklist
Too much to process? Then remember the following key points:

Your game must have a background story; therefore, all multimedia elements must be aligned with it.
Your program must be able to read any maze from a properties file and play it.
Obstacles: at least 3 with 2 explicitly explained and 1 based on your own creativity.
The character must be movable with the arrow keys in four directions and must be able to run after a Shift key press.
The character has a limited number of lives.
The character must collect a key from the maze and reach the exit before losing all lives.
Point systems: Can players get a score in the end, e.g., based on time?
Collectable lives, e.g. hearts on the ground.
Collectable power-ups (faster running, shield, ...).
On contact with any obstacle, the player loses one life.
The character must react to the environment with special VFX and sound, e.g., the character is damaged by the enemy and becomes red for a second.
HUD: Display the number of lives left and key collection status, with an arrow pointing towards the closest exit at all times (can be over the player also).
Game Menu: Available on startup and through the Esc button; must allow to continue playing, choosing a new map, or exiting.
Victory and Game over. Your game must display that the player has won or lost, stop the gameplay, and allow to return to the main menu afterwards.
Render the game using ONLY libGDX as a 2D game with a top-down view using simple 2D assets.
Support different screen sizes and camera zoom in/out.
Play background music during gameplay, in the menu and during the pause.
Use sound effects when something happens in the game.
Enemies must use AI behaviour states (e.g., Patrol / Attack / Evade / Retreat) and path-finding / steering to move intelligently inside the maze and chase/avoid the player.
There must be a Settings menu with custom key bindings; remapped keys are stored in a config file and loaded on startup.
Implement a Save / Load system that serializes the full game state (player stats, current level, inventory, etc.).
Implement a Procedural endless/survival mode where mazes or enemy patterns are generated from a seed and difficulty scales over time.
Implement an Achievements system driven by an external file and an event system (unlock achievements when conditions are met).
Provide an in-game developer console that accepts commands to change variables / give items at runtime.
Implement leaderboards (for endless/survival mode) and a menu screen to view local high scores.
Implement character progression with a skill tree: player gains XP and spends points on permanent upgrades.
Use object-orientation to implement your game. We will review your code.
Document your code and your project properly.