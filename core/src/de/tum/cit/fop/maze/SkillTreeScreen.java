package de.tum.cit.fop.maze;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import de.tum.cit.fop.maze.progression.ProgressionManager;
import de.tum.cit.fop.maze.progression.Skill;
import de.tum.cit.fop.maze.progression.SkillCategory;
import de.tum.cit.fop.maze.progression.SkillTree;
import de.tum.cit.fop.maze.ui.UISoundHelper;
import java.util.List;

/**
 * Screen for viewing and upgrading skills.
 */
public class SkillTreeScreen implements Screen {

    private final MazeRunnerGame game;
    private final Stage stage;
    private final Skin skin;
    private final OrthographicCamera camera;
    private final ProgressionManager progressionManager;
    
    // UI elements to update
    private Label pointsLabel;
    private Table skillsTable;
    private SkillCategory currentCategory = SkillCategory.MOVEMENT;

    public SkillTreeScreen(MazeRunnerGame game) {
        this.game = game;
        this.skin = game.getSkin();
        this.progressionManager = ProgressionManager.getInstance();

        camera = new OrthographicCamera();
        camera.setToOrtho(false, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        stage = new Stage(new ScreenViewport());
        
        setupUI();
    }
    
    private void setupUI() {
        Table rootTable = new Table();
        rootTable.setFillParent(true);
        rootTable.pad(20);
        stage.addActor(rootTable);
        
        // Header
        Label titleLabel = new Label("Skill Tree", skin);
        titleLabel.setFontScale(1.5f);
        rootTable.add(titleLabel).colspan(2).padBottom(10).row();
        
        pointsLabel = new Label("Available Points: " + progressionManager.getSkillPoints(), skin);
        pointsLabel.setColor(Color.GOLD);
        rootTable.add(pointsLabel).colspan(2).padBottom(20).row();
        
        // Category selection
        Table categoryTable = new Table();
        for (SkillCategory category : SkillCategory.values()) {
            TextButton catButton = new TextButton(category.name(), skin);
            UISoundHelper.addClickSound(catButton);
            if (category == currentCategory) {
                catButton.setColor(Color.CYAN);
            }
            catButton.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    currentCategory = category;
                    rebuildSkillsList();
                    // Update button colors
                    for (Actor child : categoryTable.getChildren()) {
                        child.setColor(Color.WHITE);
                    }
                    actor.setColor(Color.CYAN);
                }
            });
            categoryTable.add(catButton).pad(5);
        }
        rootTable.add(categoryTable).colspan(2).padBottom(20).row();
        
        // Skills list
        skillsTable = new Table();
        skillsTable.top();
        
        ScrollPane scrollPane = new ScrollPane(skillsTable, skin);
        scrollPane.setFadeScrollBars(false);
        rootTable.add(scrollPane).expand().fill().colspan(2).row();
        
        // Initial build
        rebuildSkillsList();
        
        // Back button
        TextButton backButton = new TextButton("Back", skin);
        UISoundHelper.addClickSound(backButton);
        backButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.goToMenu();
            }
        });
        rootTable.add(backButton).width(200).padTop(20).colspan(2);
    }
    
    private void rebuildSkillsList() {
        skillsTable.clearChildren();
        SkillTree tree = progressionManager.getSkillTree();
        List<Skill> skills = tree.getSkillsByCategory(currentCategory);
        
        for (Skill skill : skills) {
            Table skillRow = new Table(skin);
            skillRow.setBackground(skin.getDrawable("button")); // Use button background for panel
            skillRow.pad(10);
            
            // Info column
            Table infoTable = new Table();
            infoTable.align(Align.left);
            
            Label nameLabel = new Label(skill.getName() + " (" + skill.getLevelString() + ")", skin);
            nameLabel.setColor(Color.YELLOW);
            infoTable.add(nameLabel).align(Align.left).row();
            
            Label descLabel = new Label(skill.getDescription(), skin);
            descLabel.setWrap(true);
            infoTable.add(descLabel).width(400).align(Align.left).row();
            
            if (!tree.arePrerequisitesMet(skill.getId())) {
                Label reqLabel = new Label("Ref: Prerequisites not met", skin);
                reqLabel.setColor(Color.RED);
                reqLabel.setFontScale(0.8f);
                infoTable.add(reqLabel).align(Align.left);
            }
            
            skillRow.add(infoTable).expandX().fillX().left();
            
            // Action column
            boolean afford = progressionManager.getSkillPoints() > 0;
            boolean maxed = skill.isMaxed();
            boolean unlocked = tree.arePrerequisitesMet(skill.getId());
            
            String btnText = maxed ? "Maxed" : "Upgrade";
            TextButton upgradeButton = new TextButton(btnText, skin);
            upgradeButton.setDisabled(maxed || !afford || !unlocked);
            
            if (maxed) upgradeButton.setColor(Color.GRAY);
            else if (!unlocked) upgradeButton.setColor(Color.RED);
            else if (!afford) upgradeButton.setColor(Color.ORANGE);
            else upgradeButton.setColor(Color.GREEN);
            
            upgradeButton.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (progressionManager.spendSkillPoint(skill.getId())) {
                        UISoundHelper.playSound("upgrade_skill"); // Assuming custom sound or generic
                        updateUI();
                    }
                }
            });
            
            skillRow.add(upgradeButton).width(100).padLeft(20);
            
            skillsTable.add(skillRow).expandX().fillX().padBottom(10).row();
        }
    }
    
    private void updateUI() {
        pointsLabel.setText("Available Points: " + progressionManager.getSkillPoints());
        rebuildSkillsList(); // Rebuild to update button states
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0.1f, 0.1f, 0.2f, 1);
        
        camera.update();
        stage.act(delta);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
        camera.setToOrtho(false, width, height);
    }

    @Override
    public void pause() {}

    @Override
    public void resume() {}

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
    }

    @Override
    public void dispose() {
        stage.dispose();
    }
}
