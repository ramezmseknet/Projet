package de.tum.cit.fop.maze;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import de.tum.cit.fop.maze.ui.UISoundHelper;

/**
 * Screen displaying player statistics and game records.
 * Shows various gameplay metrics and personal bests.
 */
public class StatisticsScreen implements Screen {
    
    private final MazeRunnerGame game;
    private final Stage stage;
    private final OrthographicCamera camera;
    private final Viewport viewport;
    
    // Stats tracking (could be loaded from persistence)
    private int totalGamesPlayed;
    private int totalLevelsCompleted;
    private int totalDeaths;
    private int totalKeysCollected;
    private int totalEnemiesDefeated;
    private float totalPlayTime;
    private int highestScore;
    private int highestLevel;
    private float fastestLevelTime;
    private int longestStreak;
    
    /**
     * Creates a new statistics screen.
     * @param game The main game instance
     */
    public StatisticsScreen(MazeRunnerGame game) {
        this.game = game;
        
        camera = new OrthographicCamera();
        viewport = new ScreenViewport(camera);
        stage = new Stage(viewport, game.getSpriteBatch());
        
        loadStatistics();
        createUI();
    }
    
    /**
     * Loads statistics from persistence.
     */
    private void loadStatistics() {
        // In a real implementation, load these from a save file
        // For now, using placeholder values
        totalGamesPlayed = 0;
        totalLevelsCompleted = 0;
        totalDeaths = 0;
        totalKeysCollected = 0;
        totalEnemiesDefeated = 0;
        totalPlayTime = 0f;
        highestScore = 0;
        highestLevel = 1;
        fastestLevelTime = 0f;
        longestStreak = 0;
        
        // Try to load from statistics.json if it exists
        try {
            com.badlogic.gdx.files.FileHandle file = Gdx.files.local("statistics.json");
            if (file.exists()) {
                com.badlogic.gdx.utils.Json json = new com.badlogic.gdx.utils.Json();
                StatisticsData data = json.fromJson(StatisticsData.class, file);
                if (data != null) {
                    totalGamesPlayed = data.gamesPlayed;
                    totalLevelsCompleted = data.levelsCompleted;
                    totalDeaths = data.deaths;
                    totalKeysCollected = data.keysCollected;
                    totalEnemiesDefeated = data.enemiesDefeated;
                    totalPlayTime = data.playTime;
                    highestScore = data.highScore;
                    highestLevel = data.highestLevel;
                    fastestLevelTime = data.fastestTime;
                    longestStreak = data.longestStreak;
                }
            }
        } catch (Exception e) {
            Gdx.app.log("StatisticsScreen", "Could not load statistics: " + e.getMessage());
        }
    }
    
    /**
     * Creates the UI elements.
     */
    private void createUI() {
        Table mainTable = new Table();
        mainTable.setFillParent(true);
        stage.addActor(mainTable);
        
        // Title
        Label.LabelStyle titleStyle = new Label.LabelStyle(game.getSkin().getFont("font"), Color.GOLD);
        Label titleLabel = new Label("STATISTICS", titleStyle);
        titleLabel.setFontScale(2.0f);
        mainTable.add(titleLabel).padTop(30).padBottom(30).row();
        
        // Stats table in a scroll pane
        Table statsTable = new Table();
        statsTable.defaults().pad(10).left();
        
        // Add all statistics
        addStatRow(statsTable, "Games Played", String.valueOf(totalGamesPlayed));
        addStatRow(statsTable, "Levels Completed", String.valueOf(totalLevelsCompleted));
        addStatRow(statsTable, "Total Deaths", String.valueOf(totalDeaths));
        addStatRow(statsTable, "Keys Collected", String.valueOf(totalKeysCollected));
        addStatRow(statsTable, "Enemies Defeated", String.valueOf(totalEnemiesDefeated));
        addStatRow(statsTable, "Total Play Time", formatTime(totalPlayTime));
        
        // Separator
        statsTable.add(new Label("", game.getSkin())).colspan(2).height(20).row();
        
        // Personal bests section
        Label.LabelStyle headerStyle = new Label.LabelStyle(game.getSkin().getFont("font"), Color.YELLOW);
        Label bestsLabel = new Label("PERSONAL BESTS", headerStyle);
        bestsLabel.setFontScale(1.2f);
        statsTable.add(bestsLabel).colspan(2).center().padTop(20).padBottom(10).row();
        
        addStatRow(statsTable, "Highest Score", String.valueOf(highestScore));
        addStatRow(statsTable, "Highest Level", String.valueOf(highestLevel));
        if (fastestLevelTime > 0) {
            addStatRow(statsTable, "Fastest Level Time", formatTime(fastestLevelTime));
        }
        addStatRow(statsTable, "Longest Win Streak", String.valueOf(longestStreak));
        
        // Calculate some derived stats
        float avgDeaths = totalGamesPlayed > 0 ? (float) totalDeaths / totalGamesPlayed : 0;
        float avgScore = totalGamesPlayed > 0 ? (float) highestScore / totalGamesPlayed : 0;
        
        statsTable.add(new Label("", game.getSkin())).colspan(2).height(20).row();
        
        Label.LabelStyle avgStyle = new Label.LabelStyle(game.getSkin().getFont("font"), Color.CYAN);
        Label avgLabel = new Label("AVERAGES", avgStyle);
        avgLabel.setFontScale(1.2f);
        statsTable.add(avgLabel).colspan(2).center().padTop(20).padBottom(10).row();
        
        addStatRow(statsTable, "Avg Deaths/Game", String.format("%.1f", avgDeaths));
        addStatRow(statsTable, "Avg Score/Game", String.format("%.0f", avgScore));
        
        ScrollPane scrollPane = new ScrollPane(statsTable, game.getSkin());
        scrollPane.setFadeScrollBars(false);
        mainTable.add(scrollPane).expand().fill().pad(20).row();
        
        // Back button
        TextButton backButton = new TextButton("Back", game.getSkin());
        UISoundHelper.addClickSound(backButton);
        backButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.goToMenu();
            }
        });
        mainTable.add(backButton).width(200).padBottom(30);
    }
    
    /**
     * Adds a row to the statistics table.
     * @param table The table to add to
     * @param label The stat label
     * @param value The stat value
     */
    private void addStatRow(Table table, String label, String value) {
        Label.LabelStyle labelStyle = new Label.LabelStyle(game.getSkin().getFont("font"), Color.WHITE);
        Label.LabelStyle valueStyle = new Label.LabelStyle(game.getSkin().getFont("font"), Color.GREEN);
        
        Label labelWidget = new Label(label + ":", labelStyle);
        Label valueWidget = new Label(value, valueStyle);
        
        table.add(labelWidget).align(Align.left).width(250);
        table.add(valueWidget).align(Align.right).width(150).row();
    }
    
    /**
     * Formats time in seconds to a readable string.
     * @param seconds Time in seconds
     * @return Formatted time string
     */
    private String formatTime(float seconds) {
        if (seconds <= 0) return "N/A";
        
        int hours = (int) (seconds / 3600);
        int minutes = (int) ((seconds % 3600) / 60);
        int secs = (int) (seconds % 60);
        
        if (hours > 0) {
            return String.format("%dh %02dm %02ds", hours, minutes, secs);
        } else if (minutes > 0) {
            return String.format("%dm %02ds", minutes, secs);
        } else {
            return String.format("%.1fs", seconds);
        }
    }
    
    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }
    
    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.1f, 0.1f, 0.15f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        
        stage.act(delta);
        stage.draw();
    }
    
    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }
    
    @Override
    public void pause() {}
    
    @Override
    public void resume() {}
    
    @Override
    public void hide() {}
    
    @Override
    public void dispose() {
        stage.dispose();
    }
    
    /**
     * Data class for JSON serialization.
     */
    public static class StatisticsData {
        public int gamesPlayed;
        public int levelsCompleted;
        public int deaths;
        public int keysCollected;
        public int enemiesDefeated;
        public float playTime;
        public int highScore;
        public int highestLevel;
        public float fastestTime;
        public int longestStreak;
    }
}
