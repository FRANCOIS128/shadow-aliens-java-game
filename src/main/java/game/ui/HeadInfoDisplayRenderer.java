package game.ui;

import bagel.Font;
import bagel.Image;

import game.data.GameDataUtils;

import java.util.Properties;

/** Draws the life icons and the three status labels in their configured positions. */
public class HeadInfoDisplayRenderer extends OverlayRenderer {
    private record Label(String text, double x, double y) {
        static Label read(Properties props, String key, String defaultText) {
            String text = props.getProperty(key + ".text", defaultText);
            double[] position = GameDataUtils.parsePair(props.getProperty(key + ".pos"));
            return new Label(text, position[0], position[1]);
        }
    }

    private final Image playerLifeImage;
    private final double playerLivesStartX;
    private final double playerLivesStartY;
    private final double playerLivesGap;
    private final Font hudFont;
    private final Label waveLabel;
    private final Label scoreLabel;
    private final Label weaponLabel;

    public HeadInfoDisplayRenderer(Properties gameProps) {
        super(gameProps);
        this.playerLifeImage = new Image(gameProps.getProperty("playerLives.image"));
        double[] livesStart = GameDataUtils.parsePair(gameProps.getProperty("playerLives.startPosition"));
        this.playerLivesStartX = livesStart[0];
        this.playerLivesStartY = livesStart[1];
        this.playerLivesGap = GameDataUtils.parseDouble(gameProps, "playerLives.gap");

        this.hudFont = font();

        this.waveLabel = Label.read(gameProps, "wave", null);
        this.scoreLabel = Label.read(gameProps, "score", null);
        this.weaponLabel = Label.read(gameProps, "weapon", "WEAPON");
    }

    public void render(int score, int remainingLives, int waveNumber, String weaponName) {
        renderLives(remainingLives);
        drawLabel(waveLabel, Integer.toString(waveNumber));
        drawLabel(scoreLabel, Integer.toString(score));
        drawLabel(weaponLabel, weaponName);
    }

    private void drawLabel(Label label, String value) {
        drawAt(hudFont, label.text() + " " + value, label.x(), label.y());
    }

    private void renderLives(int remainingLives) {
        for (int i = 0; i < remainingLives; i++) {
            playerLifeImage.draw(playerLivesStartX + i * playerLivesGap, playerLivesStartY);
        }
    }
}
