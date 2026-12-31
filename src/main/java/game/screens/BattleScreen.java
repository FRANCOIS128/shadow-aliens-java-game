package game.screens;

import bagel.Input;
import bagel.Keys;

import game.core.CollisionSystem;
import game.core.ScoreManager;
import game.core.ScreenState;
import game.core.TimeScaleController;
import game.core.WaveManager;
import game.core.Weapon;
import game.entities.Explosion;
import game.entities.GameEntity;
import game.entities.Player;
import game.entities.enemy.EnemyShip;
import game.entities.powerup.PowerUp;
import game.entities.projectile.EnemyProjectile;
import game.entities.projectile.HomingProjectile;
import game.entities.projectile.PlayerProjectile;
import game.ui.HeadInfoDisplayRenderer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;

/** Handles key presses once per rendered frame and movement once per simulation step. */
public class BattleScreen implements GameScreen {
    private static final List<Keys> WEAPON_KEYS = List.of(Keys.NUM_1, Keys.NUM_2, Keys.NUM_3, Keys.NUM_4);

    private final Properties gameProps;
    private final double screenHeight;
    private final Player player;
    private final List<PlayerProjectile> playerProjectiles;
    private final List<EnemyProjectile> enemyProjectiles;
    private final List<EnemyShip> enemies;
    private final List<PowerUp> powerUps;
    private final List<Explosion> explosions;
    private final TimeScaleController timeScaleController;
    private final WaveManager waveManager;
    private final ScoreManager scoreManager;
    private final CollisionSystem collisionSystem;
    private final HeadInfoDisplayRenderer hudRenderer;

    private boolean devInvincible;
    // Slow motion can skip a simulation step. Keep the shot until the next one.
    private boolean shotQueued;

    public BattleScreen(Properties gameProps, double screenWidth, double screenHeight) {
        this.gameProps = gameProps;
        this.screenHeight = screenHeight;
        this.player = new Player(gameProps, screenWidth);
        this.playerProjectiles = new ArrayList<>();
        this.enemyProjectiles = new ArrayList<>();
        this.enemies = new ArrayList<>();
        this.powerUps = new ArrayList<>();
        this.explosions = new ArrayList<>();
        this.timeScaleController = new TimeScaleController();
        this.waveManager = new WaveManager(gameProps);
        this.scoreManager = new ScoreManager(gameProps);
        this.collisionSystem = new CollisionSystem(gameProps);
        this.hudRenderer = new HeadInfoDisplayRenderer(gameProps);
        reset();
    }

    public final void reset() {
        shotQueued = false;
        devInvincible = false;
        clearWaveEntities();
        explosions.clear();
        player.reset();
        timeScaleController.reset();
        waveManager.reset();
        scoreManager.reset();
    }

    @Override
    public ScreenState update(Input input) {
        ScreenState devResult = handleDebugKeys(input);
        if (devResult != null) {
            return devResult;
        }
        if (input.wasPressed(Keys.ESCAPE)) {
            return ScreenState.PAUSE;
        }
        handleWeaponSelection(input);
        if (input.wasPressed(Keys.SPACE) && player.canShoot()) {
            shotQueued = true;
        }
        int simulationSteps = timeScaleController.nextSimulationStepsForRenderFrame();
        for (int step = 0; step < simulationSteps; step++) {
            ScreenState stepResult = simulateOneFrame(input);
            if (stepResult != ScreenState.BATTLE) {
                return stepResult;
            }
        }
        return ScreenState.BATTLE;
    }

    public ScreenState handleDevKeysWhilePaused(Input input) {
        return handleDebugKeys(input);
    }

    @Override
    public void render() {
        explosions.forEach(Explosion::render);
        powerUps.forEach(PowerUp::render);
        player.render();
        enemies.forEach(EnemyShip::render);
        enemyProjectiles.forEach(EnemyProjectile::render);
        playerProjectiles.forEach(PlayerProjectile::render);
        hudRenderer.render(scoreManager.getScore(), player.getRemainingLives(),
                waveManager.getCurrentWaveNumber(), player.getWeapon().displayName());
    }

    public String getDisplayedTimescaleText() {
        return timeScaleController.getDisplayedTimescaleText();
    }

    public int getScore() {
        return scoreManager.getScore();
    }

    private ScreenState simulateOneFrame(Input input) {
        player.handleHorizontalInput(input);
        player.update();
        handleShoot();
        waveManager.update(enemies, powerUps, gameProps);
        updateEntities();
        return checkWaveStatus();
    }

    private ScreenState handleDebugKeys(Input input) {
        if (input.wasPressed(Keys.R)) {
            return ScreenState.START;
        }
        if (input.wasPressed(Keys.I)) {
            devInvincible = !devInvincible;
            player.setDevInvincible(devInvincible);
        }
        if (input.wasPressed(Keys.G)) {
            timeScaleController.increase();
        }
        if (input.wasPressed(Keys.F)) {
            timeScaleController.decrease();
        }
        if (input.wasPressed(Keys.N)) {
            skipToNextWave();
            if (waveManager.areAllWavesComplete()) {
                return ScreenState.END_WIN;
            }
        }
        return null;
    }

    private void handleWeaponSelection(Input input) {
        for (int i = 0; i < WEAPON_KEYS.size(); i++) {
            if (input.wasPressed(WEAPON_KEYS.get(i))) {
                Weapon weapon = Weapon.fromSelection(i + 1);
                if (weapon != null) {
                    player.selectWeapon(weapon);
                }
            }
        }
    }

    private void handleShoot() {
        if (!shotQueued) {
            return;
        }
        if (player.canShoot()) {
            playerProjectiles.addAll(player.shoot(gameProps));
            player.startShootCooldown();
        }
        shotQueued = false;
    }

    private void updateEntities() {
        updateEnemiesWithShooting();
        steerHomingProjectiles();
        updateAndPrune(playerProjectiles);
        updateAndPrune(enemyProjectiles);
        updateAndPrune(powerUps);
        updateAndPrune(explosions);
        handleCollisions();
    }

    private void steerHomingProjectiles() {
        for (PlayerProjectile projectile : playerProjectiles) {
            if (projectile instanceof HomingProjectile homing) {
                EnemyShip target = nearestEnemyTo(homing.getX(), homing.getY());
                if (target != null) {
                    homing.steerToward(target.getX(), target.getY());
                }
            }
        }
    }

    private EnemyShip nearestEnemyTo(double x, double y) {
        EnemyShip nearest = null;
        double bestDistance = Double.MAX_VALUE;
        for (EnemyShip enemy : enemies) {
            double distance = Math.hypot(enemy.getX() - x, enemy.getY() - y);
            if (distance < bestDistance) {
                bestDistance = distance;
                nearest = enemy;
            }
        }
        return nearest;
    }

    private void updateAndPrune(List<? extends GameEntity> entities) {
        var iterator = entities.iterator();
        while (iterator.hasNext()) {
            GameEntity entity = iterator.next();
            entity.update();
            if (entity.shouldBeRemoved(screenHeight)) {
                iterator.remove();
            }
        }
    }

    private void updateEnemiesWithShooting() {
        int waveFrame = waveManager.getCurrentFrame();
        Iterator<EnemyShip> iterator = enemies.iterator();
        while (iterator.hasNext()) {
            EnemyShip enemy = iterator.next();
            enemy.update();
            if (enemy.canShoot(waveFrame)) {
                enemyProjectiles.addAll(enemy.shoot(gameProps));
            }
            if (enemy.shouldBeRemoved(screenHeight)) {
                iterator.remove();
            }
        }
    }

    // Resolve hits on ships before deflections. A projectile can score only once.
    private void handleCollisions() {
        collisionSystem.handlePlayerProjectileEnemyCollisions(
                playerProjectiles, enemies, explosions, scoreManager);
        collisionSystem.handleProjectileProjectileCollisions(
                playerProjectiles, enemyProjectiles, explosions, scoreManager);
        collisionSystem.handlePlayerEnemyCollisions(
                enemies, player, explosions, scoreManager);
        collisionSystem.handlePlayerEnemyProjectileCollisions(
                enemyProjectiles, player, explosions, scoreManager);
        collisionSystem.handlePlayerPowerUpCollisions(
                powerUps, player, scoreManager);
    }

    private ScreenState checkWaveStatus() {
        if (!player.isAlive()) {
            return ScreenState.END_LOSE;
        }
        if (waveManager.isCurrentWaveComplete(enemies, enemyProjectiles, powerUps)) {
            scoreManager.addWaveCompletedScore();
            if (!waveManager.moveToNextWave()) {
                return ScreenState.END_WIN;
            }
        }
        return ScreenState.BATTLE;
    }

    // Existing explosions finish playing when skipping a wave. A full reset clears them too.
    private void clearWaveEntities() {
        playerProjectiles.clear();
        enemyProjectiles.clear();
        enemies.clear();
        powerUps.clear();
    }

    private void skipToNextWave() {
        clearWaveEntities();
        scoreManager.addWaveCompletedScore();
        waveManager.moveToNextWave();
    }
}
