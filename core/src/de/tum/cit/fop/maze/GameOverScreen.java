package de.tum.cit.fop.maze;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import de.tum.cit.fop.maze.audio.AudioManager;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import de.tum.cit.fop.maze.screen.AbstractScreen;
import de.tum.cit.fop.maze.ui.UISoundHelper;

/**
 * Game Over screen displayed when the player loses all lives.
 * Extends AbstractScreen for common screen functionality.
 */
public class GameOverScreen extends AbstractScreen {

    private final String levelFile;

    public GameOverScreen(MazeRunnerGame game, String levelFile) {
        super(game, AbstractScreen.DEFAULT_ZOOM);
        this.levelFile = levelFile;


        Table table = new Table();
        table.setFillParent(true);
        stage.addActor(table);

        // Title
        Label titleLabel = new Label("GAME OVER", game.getSkin(), "title");
        titleLabel.setColor(1f, 0.3f, 0.3f, 1f);
        table.add(titleLabel).padBottom(40).row();

        table.add(new Label("You ran out of lives!", game.getSkin())).padBottom(80).row();

        // Retry button
        TextButton retryButton = new TextButton("Try Again", game.getSkin());
        table.add(retryButton).width(300).padBottom(20).row();
        UISoundHelper.addClickSound(retryButton);
        retryButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                // Restart the same level
                game.goToGame(levelFile);
            }
        });

        // Menu button
        TextButton menuButton = new TextButton("Return to Menu", game.getSkin());
        table.add(menuButton).width(300).row();
        UISoundHelper.addClickSound(menuButton);
        menuButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.goToMenu();
            }
        });
    }

    @Override
    protected void draw(float delta) {
        Gdx.gl.glClearColor(0.1f, 0.05f, 0.05f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.draw();
    }

    @Override
    public void show() {
        super.show();
        AudioManager.getInstance().playMenuMusic();
    }
}
