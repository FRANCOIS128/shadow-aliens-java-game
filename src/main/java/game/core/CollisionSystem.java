package game.core;

import game.entities.Explosion;
import game.entities.GameEntity;
import game.entities.Player;
import game.entities.enemy.EnemyShip;
import game.entities.powerup.PowerUp;
import game.entities.projectile.EnemyProjectile;
import game.entities.projectile.PlayerProjectile;

import java.util.Iterator;
import java.util.List;
import java.util.Properties;

/** Resolves collisions in list order, consuming each projectile on its first hit. */
public final class CollisionSystem {
    private final Properties gameProps;

    public CollisionSystem(Properties gameProps) {
        this.gameProps = gameProps;
    }

    /** Ramming a boss may only damage it. A ram never awards a kill bonus. */
    public void handlePlayerEnemyCollisions(List<EnemyShip> enemies,
                                            Player player,
                                            List<Explosion> explosions,
                                            ScoreManager score) {
        Iterator<EnemyShip> iterator = enemies.iterator();
        while (iterator.hasNext()) {
            EnemyShip enemy = iterator.next();
            if (!player.getBoundingBox().intersects(enemy.getBoundingBox())) {
                continue;
            }
            boolean destroyed = enemy.takeDamage(enemy.ramDamage());
            explosions.add(explosionAt(enemy, destroyed ? ExplosionSize.LARGE : ExplosionSize.SMALL));
            damagePlayer(player, score);
            if (destroyed) {
                iterator.remove();
            }
        }
    }

    public void handlePlayerEnemyProjectileCollisions(List<EnemyProjectile> enemyProjectiles,
                                                      Player player,
                                                      List<Explosion> explosions,
                                                      ScoreManager score) {
        Iterator<EnemyProjectile> iterator = enemyProjectiles.iterator();
        while (iterator.hasNext()) {
            EnemyProjectile projectile = iterator.next();
            if (!player.getBoundingBox().intersects(projectile.getBoundingBox())) {
                continue;
            }
            explosions.add(explosionAt(projectile, ExplosionSize.SMALL));
            damagePlayer(player, score);
            iterator.remove();
        }
    }

    public void handlePlayerPowerUpCollisions(List<PowerUp> powerUps,
                                              Player player,
                                              ScoreManager score) {
        Iterator<PowerUp> iterator = powerUps.iterator();
        while (iterator.hasNext()) {
            PowerUp powerUp = iterator.next();
            if (!player.getBoundingBox().intersects(powerUp.getBoundingBox())) {
                continue;
            }
            player.activatePowerUp(powerUp);
            score.addPowerUpScore();
            iterator.remove();
        }
    }

    /** Show a hit at the projectile position and a kill at the ship's centre. */
    public void handlePlayerProjectileEnemyCollisions(List<PlayerProjectile> playerProjectiles,
                                                      List<EnemyShip> enemies,
                                                      List<Explosion> explosions,
                                                      ScoreManager score) {
        Iterator<PlayerProjectile> projectileIterator = playerProjectiles.iterator();
        while (projectileIterator.hasNext()) {
            PlayerProjectile projectile = projectileIterator.next();
            Iterator<EnemyShip> enemyIterator = enemies.iterator();
            while (enemyIterator.hasNext()) {
                EnemyShip enemy = enemyIterator.next();
                if (!projectile.getBoundingBox().intersects(enemy.getBoundingBox())) {
                    continue;
                }
                if (enemy.takeDamage(projectile.getDamage())) {
                    explosions.add(explosionAt(enemy, ExplosionSize.LARGE));
                    score.addDestroyedEnemyScore(enemy.getType());
                    enemyIterator.remove();
                } else {
                    explosions.add(explosionAt(projectile, ExplosionSize.SMALL));
                }
                projectileIterator.remove();
                break;
            }
        }
    }

    public void handleProjectileProjectileCollisions(List<PlayerProjectile> playerProjectiles,
                                                     List<EnemyProjectile> enemyProjectiles,
                                                     List<Explosion> explosions,
                                                     ScoreManager score) {
        Iterator<PlayerProjectile> playerIterator = playerProjectiles.iterator();
        while (playerIterator.hasNext()) {
            PlayerProjectile playerProjectile = playerIterator.next();
            Iterator<EnemyProjectile> enemyIterator = enemyProjectiles.iterator();
            while (enemyIterator.hasNext()) {
                EnemyProjectile enemyProjectile = enemyIterator.next();
                if (!playerProjectile.getBoundingBox().intersects(enemyProjectile.getBoundingBox())) {
                    continue;
                }
                explosions.add(explosionAt(enemyProjectile, ExplosionSize.SMALL));
                score.addHitProjectileScore();
                enemyIterator.remove();
                playerIterator.remove();
                break;
            }
        }
    }

    private Explosion explosionAt(GameEntity entity, ExplosionSize size) {
        return new Explosion(gameProps, entity.getX(), entity.getY(), size);
    }

    private static void damagePlayer(Player player, ScoreManager score) {
        if (player.takeHit()) {
            score.subtractPlayerHitScore();
        }
    }
}
