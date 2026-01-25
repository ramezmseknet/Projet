package de.tum.cit.fop.maze;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import de.tum.cit.fop.maze.audio.AudioManager;
import de.tum.cit.fop.maze.progression.ProgressionManager;
import de.tum.cit.fop.maze.screen.AbstractScreen;
import de.tum.cit.fop.maze.ui.AnimatedBackground;
import de.tum.cit.fop.maze.ui.UISoundHelper;

/**
 * The FinishScreen class displays a victory screen when the player completes
 * the maze.
 * Extends AbstractScreen for common screen functionality.
 */
public class FinishScreen extends AbstractScreen {

    private final AnimatedBackground background;

    /**
     * Creates a FinishScreen without XP reward (legacy constructor).
     */
    public FinishScreen(MazeRunnerGame game) {
        this(game, 1, 0, 3, 0);
    }

    /**
     * Creates a FinishScreen and awards XP based on player performance.
     *
     * @param game           The game instance
     * @param levelNumber    The level that was completed (1-5 for campaign)
     * @param timeTaken      Time taken in seconds
     * @param livesRemaining Lives remaining at completion
     * @param score          Score achieved
     */
    public FinishScreen(MazeRunnerGame game, int levelNumber, float timeTaken, int livesRemaining, int score) {
        super(game, AbstractScreen.DEFAULT_ZOOM);
        this.background = new AnimatedBackground("backgrounds/menu_bg_sheet.png", 10, 6, 0.25f);

        // Play menu music instead of game music
        AudioManager.getInstance().playMenuMusic();

        // Calculate and award XP
        ProgressionManager progression = ProgressionManager.getInstance();
        int xpEarned = progression.calculateLevelXP(levelNumber, timeTaken, livesRemaining, score);
        progression.addXP(xpEarned);

        Table table = new Table();
        table.setFillParent(true);
        stage.addActor(table);

        table.add(new Label("Congratulations!", game.getSkin(), "title")).padBottom(40).row();
        table.add(new Label("You completed the maze!", game.getSkin())).padBottom(20).row();

        // Show stats
        table.add(new Label("Score: " + score, game.getSkin())).padBottom(10).row();
        table.add(new Label("Time: " + formatTime(timeTaken), game.getSkin())).padBottom(10).row();
        table.add(new Label("Lives Remaining: " + livesRemaining, game.getSkin())).padBottom(10).row();
        table.add(new Label("XP Earned: +" + xpEarned, game.getSkin())).padBottom(10).row();
        table.add(new Label("Level: " + progression.getLevel() + " (" +
                progression.getCurrentXP() + "/" + progression.getXPForNextLevel() + " XP)",
                game.getSkin())).padBottom(40).row();

        TextButton newGameButton = new TextButton("New Game", game.getSkin());
        table.add(newGameButton).width(300).padBottom(20).row();
        UISoundHelper.addClickSound(newGameButton);
        newGameButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.goToLevelSelection();
            }
        });

        TextButton menuButton = new TextButton("Return to Menu", game.getSkin());
        table.add(menuButton).width(300).row();
        UISoundHelper.addClickSound(menuButton);
        menuButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.goToMenu();
            }
        });

        // Install arrow navigation between the two buttons
        com.badlogic.gdx.utils.Array<com.badlogic.gdx.scenes.scene2d.ui.TextButton> navButtons = new com.badlogic.gdx.utils.Array<>();
        navButtons.add(newGameButton, menuButton);
        de.tum.cit.fop.maze.ui.UIInputHelper.installVerticalNavigation(stage, navButtons);
    }

    @Override
    protected void draw(float delta) {
        background.update(delta);
        background.render(game.getSpriteBatch());
        stage.draw();
    }

    @Override
    public void dispose() {
        background.dispose();
        super.dispose();
    }

    /**
     * Formats time in seconds to MM:SS format.
     */
    private String formatTime(float seconds) {
        int mins = (int) (seconds / 60);
        int secs = (int) (seconds % 60);
        return String.format("%02d:%02d", mins, secs);
    }
}
