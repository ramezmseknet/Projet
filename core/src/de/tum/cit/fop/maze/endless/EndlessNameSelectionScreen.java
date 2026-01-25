package de.tum.cit.fop.maze.endless;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import de.tum.cit.fop.maze.MazeRunnerGame;
import de.tum.cit.fop.maze.screen.AbstractScreen;
import de.tum.cit.fop.maze.ui.UISoundHelper;

/**
 * Screen for selecting player name before starting endless mode.
 * Displays 4 predefined player names to choose from.
 */
public class EndlessNameSelectionScreen extends AbstractScreen {

    private static final String[] PLAYER_NAMES = {"aHozi", "Alea", "Blendi", "Ramez"};

    public EndlessNameSelectionScreen(MazeRunnerGame game) {
        super(game, AbstractScreen.DEFAULT_ZOOM);
        setupUI();
    }

    private void setupUI() {
        Table table = new Table();
        table.setFillParent(true);
        stage.addActor(table);

        // Title
        Label titleLabel = new Label("ENDLESS MODE", game.getSkin(), "title");
        titleLabel.setColor(Color.GOLD);
        table.add(titleLabel).padBottom(20).row();

        // Subtitle
        Label subtitleLabel = new Label("Select Your Player", game.getSkin());
        subtitleLabel.setColor(Color.WHITE);
        subtitleLabel.setFontScale(1.2f);
        table.add(subtitleLabel).padBottom(40).row();

        // Player name buttons
        for (String playerName : PLAYER_NAMES) {
            TextButton nameButton = new TextButton(playerName, game.getSkin());
            nameButton.getLabel().setFontScale(1.1f);
            UISoundHelper.addClickSound(nameButton);

            final String selectedName = playerName;
            nameButton.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    startEndlessMode(selectedName);
                }
            });

            table.add(nameButton).width(250).height(60).padBottom(15).row();
        }

        // Back button
        table.row().padTop(30);
        TextButton backButton = new TextButton("Back", game.getSkin());
        UISoundHelper.addClickSound(backButton);
        backButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.goToLevelSelection();
            }
        });
        table.add(backButton).width(200).height(50);
    }

    private void startEndlessMode(String playerName) {
        game.setScreen(new EndlessGameScreen(game, playerName));
    }

    @Override
    protected void draw(float delta) {
        Gdx.gl.glClearColor(0f, 0.1f, 0.15f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.draw();
    }

    @Override
    public void show() {
        super.show();
        Gdx.input.setInputProcessor(stage);
    }
}
