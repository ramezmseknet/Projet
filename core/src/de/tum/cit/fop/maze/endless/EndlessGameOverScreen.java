package de.tum.cit.fop.maze.endless;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Json;
import de.tum.cit.fop.maze.LeaderboardScreen;
import de.tum.cit.fop.maze.MazeRunnerGame;
import de.tum.cit.fop.maze.audio.AudioManager;
import de.tum.cit.fop.maze.screen.AbstractScreen;
import de.tum.cit.fop.maze.ui.UISoundHelper;

/**
 * Game over screen for endless mode showing run statistics.
 */
public class EndlessGameOverScreen extends AbstractScreen {

    private final EndlessRunStats stats;

    public EndlessGameOverScreen(MazeRunnerGame game, EndlessRunStats stats) {
        super(game, AbstractScreen.DEFAULT_ZOOM);
        this.stats = stats;

        if (stats == null) {
            throw new IllegalArgumentException("EndlessRunStats cannot be null");
        }

        // Save score to leaderboard
        saveScoreToLeaderboard();

        setupUI();
    }

    /**
     * Saves the current run's score to the leaderboard.
     */
    private void saveScoreToLeaderboard() {
        LeaderboardScreen.LeaderboardEntry entry = new LeaderboardScreen.LeaderboardEntry(
                stats.getPlayerName(),
                stats.getScore(),
                "endless",
                stats.getTotalTime()
        );
        LeaderboardScreen.saveScore(entry);
    }

    private void setupUI() {
        Table table = new Table();
        table.setFillParent(true);
        stage.addActor(table);

        // Title
        Label titleLabel = new Label("GAME OVER", game.getSkin(), "title");
        titleLabel.setColor(Color.RED);
        table.add(titleLabel).padBottom(20).row();

        // Wave subtitle
        Label waveLabel = new Label("You reached Wave " + (stats.getWavesCompleted() + 1), game.getSkin());
        waveLabel.setColor(Color.GOLD);
        waveLabel.setFontScale(1.2f);
        table.add(waveLabel).padBottom(40).row();

        // Stats table with better formatting
        Table statsTable = new Table();
        statsTable.defaults().pad(8).space(10);

        // Score (highlighted)
        addStatRow(statsTable, "Final Score:", String.valueOf(stats.getScore()), Color.WHITE, Color.YELLOW, 1.3f);

        // Other stats
        addStatRow(statsTable, "Waves Completed:", String.valueOf(stats.getWavesCompleted()), Color.LIGHT_GRAY, Color.CYAN, 1.0f);
        addStatRow(statsTable, "Total Time:", stats.getFormattedTime(), Color.LIGHT_GRAY, Color.YELLOW, 1.0f);
        addStatRow(statsTable, "Enemies Defeated:", String.valueOf(stats.getEnemiesDefeated()), Color.LIGHT_GRAY, Color.ORANGE, 1.0f);
        addStatRow(statsTable, "Hearts Collected:", String.valueOf(stats.getHeartsCollected()), Color.LIGHT_GRAY, Color.PINK, 1.0f);
        addStatRow(statsTable, "Damage Taken:", String.valueOf(stats.getTotalDamageTaken()), Color.LIGHT_GRAY, Color.RED, 1.0f);

        table.add(statsTable).padBottom(40).row();

        // Performance rating with larger text
        String rating = calculateRating();
        Label ratingLabel = new Label("Rating: " + rating, game.getSkin());
        ratingLabel.setColor(getRatingColor(rating));
        ratingLabel.setFontScale(1.5f);
        table.add(ratingLabel).padBottom(20).row();

        // Leaderboard section
        Label leaderboardTitle = new Label("-- LEADERBOARD --", game.getSkin());
        leaderboardTitle.setColor(Color.CYAN);
        table.add(leaderboardTitle).padBottom(10).row();

        Table leaderboardTable = createLeaderboardTable();
        table.add(leaderboardTable).padBottom(30).row();

        // Buttons with better spacing
        Table buttonTable = new Table();
        buttonTable.defaults().space(20);

        TextButton retryButton = new TextButton("Try Again", game.getSkin());
        UISoundHelper.addClickSound(retryButton);
        retryButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.setScreen(new EndlessGameScreen(game, stats.getPlayerName()));
            }
        });
        buttonTable.add(retryButton).width(200).height(50);

        TextButton menuButton = new TextButton("Main Menu", game.getSkin());
        UISoundHelper.addClickSound(menuButton);
        menuButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.goToMenu();
            }
        });
        buttonTable.add(menuButton).width(200).height(50);

        table.add(buttonTable).row();
    }

    /**
     * Adds a stat row with customizable colors and scale.
     */
    private void addStatRow(Table table, String label, String value, Color labelColor, Color valueColor, float scale) {
        Label labelL = new Label(label, game.getSkin());
        labelL.setColor(labelColor);
        labelL.setFontScale(scale);

        Label valueL = new Label(value, game.getSkin());
        valueL.setColor(valueColor);
        valueL.setFontScale(scale);

        table.add(labelL).left().padRight(20);
        table.add(valueL).right().row();
    }

    /**
     * Calculates a performance rating based on stats.
     */
    private String calculateRating() {
        int score = stats.getScore();
        int waves = stats.getWavesCompleted();

        if (waves >= 20 || score >= 50000) return "S";
        if (waves >= 15 || score >= 30000) return "A";
        if (waves >= 10 || score >= 15000) return "B";
        if (waves >= 5 || score >= 5000) return "C";
        if (waves >= 3 || score >= 2000) return "D";
        return "F";
    }

    /**
     * Gets the color for a rating.
     */
    private Color getRatingColor(String rating) {
        switch (rating) {
            case "S": return Color.GOLD;
            case "A": return Color.GREEN;
            case "B": return Color.CYAN;
            case "C": return Color.YELLOW;
            case "D": return Color.ORANGE;
            default: return Color.RED;
        }
    }

    /**
     * Creates a table displaying the top endless mode scores.
     */
    private Table createLeaderboardTable() {
        Table leaderboardTable = new Table();
        leaderboardTable.defaults().pad(3, 10, 3, 10);

        // Load leaderboard data
        Array<LeaderboardScreen.LeaderboardEntry> entries = loadEndlessLeaderboard();

        if (entries.size == 0) {
            Label noScores = new Label("No scores yet!", game.getSkin());
            noScores.setColor(Color.GRAY);
            leaderboardTable.add(noScores);
            return leaderboardTable;
        }

        // Show top 4 scores (one for each player)
        int rank = 1;
        for (LeaderboardScreen.LeaderboardEntry entry : entries) {
            if (rank > 4) break;

            Color rowColor = Color.WHITE;
            if (rank == 1) rowColor = Color.GOLD;
            else if (rank == 2) rowColor = new Color(0.75f, 0.75f, 0.75f, 1f);
            else if (rank == 3) rowColor = new Color(0.8f, 0.5f, 0.2f, 1f);

            // Highlight current player's score
            if (entry.playerName.equals(stats.getPlayerName()) &&
                entry.score == stats.getScore()) {
                rowColor = Color.LIME;
            }

            Label rankLabel = new Label(rank + ".", game.getSkin());
            rankLabel.setColor(rowColor);

            Label nameLabel = new Label(entry.playerName, game.getSkin());
            nameLabel.setColor(rowColor);

            Label scoreLabel = new Label(String.valueOf(entry.score), game.getSkin());
            scoreLabel.setColor(rowColor);

            leaderboardTable.add(rankLabel).width(30);
            leaderboardTable.add(nameLabel).width(100).left();
            leaderboardTable.add(scoreLabel).width(80).right();
            leaderboardTable.row();

            rank++;
        }

        return leaderboardTable;
    }

    /**
     * Loads endless mode scores from the leaderboard file.
     * Only returns the best score for each player.
     */
    private Array<LeaderboardScreen.LeaderboardEntry> loadEndlessLeaderboard() {
        Array<LeaderboardScreen.LeaderboardEntry> endlessEntries = new Array<>();
        java.util.Map<String, LeaderboardScreen.LeaderboardEntry> bestScores = new java.util.HashMap<>();

        try {
            FileHandle file = Gdx.files.local("leaderboard.json");
            if (file.exists()) {
                Json json = new Json();
                LeaderboardScreen.LeaderboardData data = json.fromJson(LeaderboardScreen.LeaderboardData.class, file);
                for (LeaderboardScreen.LeaderboardEntry entry : data.entries) {
                    if (entry.levelId.contains("endless")) {
                        // Only keep the best score for each player
                        LeaderboardScreen.LeaderboardEntry existing = bestScores.get(entry.playerName);
                        if (existing == null || entry.score > existing.score) {
                            bestScores.put(entry.playerName, entry);
                        }
                    }
                }
            }
        } catch (Exception e) {
            Gdx.app.error("EndlessGameOverScreen", "Failed to load leaderboard: " + e.getMessage());
        }

        // Convert to array and sort by score descending
        for (LeaderboardScreen.LeaderboardEntry entry : bestScores.values()) {
            endlessEntries.add(entry);
        }
        endlessEntries.sort((a, b) -> Integer.compare(b.score, a.score));

        return endlessEntries;
    }

    @Override
    protected void draw(float delta) {
        Gdx.gl.glClearColor(0.1f, 0.05f, 0.1f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.draw();
    }

    @Override
    public void show() {
        super.show();
        Gdx.input.setInputProcessor(stage);
        AudioManager.getInstance().playMenuMusic();
    }

    @Override
    public void hide() {
        AudioManager.getInstance().stopMusic();
    }
}
