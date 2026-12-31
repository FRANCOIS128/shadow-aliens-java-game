# Shadow Aliens

[![CI](https://github.com/FRANCOIS128/shadow-aliens-java-game/actions/workflows/ci.yml/badge.svg)](https://github.com/FRANCOIS128/shadow-aliens-java-game/actions/workflows/ci.yml)
[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://adoptium.net/)
[![Build](https://img.shields.io/badge/build-Maven-blue.svg)](https://maven.apache.org/)
[![Tests](https://img.shields.io/badge/tests-JUnit%205-success.svg)](https://junit.org/junit5/)

Shadow Aliens is a 2D Java game built with the [BAGEL](https://github.com/eleanor-em/bagel) library. Switch between four weapons as you work through five waves and take on the final boss.

**[Download v1.0.0](https://github.com/FRANCOIS128/shadow-aliens-java-game/releases/tag/v1.0.0)** · [Controls](#controls) · [Build from source](#getting-started)

Download `shadow-aliens-1.0.0.zip` from the release page and unpack it. Run the game from the extracted folder with Java 21 or later. On macOS, use `java -XstartOnFirstThread -jar shadow-aliens.jar`. On Windows or Linux, use `java -jar shadow-aliens.jar`.

![Shadow Aliens gameplay](display.GIF)

## Highlights

This started as a University of Melbourne object-oriented programming assignment. I extended it with a local high-score table and a packaged release. GitHub Actions runs 49 JUnit 5 tests for the game logic.

- Edit `gameData.properties` to change wave timing, spawn positions and scoring without recompiling.
- Projectiles, power-ups and explosions share an update and removal loop. Enemies also need a firing step.
- Switching screens keeps the start menu, battle, pause and end states separate.
- The cannon, spread shot, laser and homing missile each have their own firing rules.
- Development controls let you slow down the simulation or skip to the boss to test a particular encounter.

## Tech stack

| Area        | Choice                                             |
|-------------|----------------------------------------------------|
| Language    | Java 21 (LTS)                                       |
| Game library| BAGEL (bundled), backed by LWJGL 3 / OpenGL / GLFW |
| Build       | Maven, `maven-shade-plugin` for the runnable jar    |
| Testing     | JUnit 5 (Jupiter)                                   |
| CI          | GitHub Actions                                      |

---

## Architecture

Packages separate the game rules from drawing and input handling.

```
game
├── ShadowAliens          # thin entry point: load data, open window, delegate
├── core                  # game systems (waves, scoring, collisions, timescale)
├── screens               # GameScreen state machine + ScreenManager
├── entities              # GameEntity hierarchy (player, enemies, projectiles…)
│   ├── enemy             #   RegularEnemy / StrafingEnemy / ShootingEnemy
│   ├── projectile        #   PlayerProjectile / EnemyProjectile
│   └── powerup           #   Shield / Life / Cooldown / Engine power-ups
├── ui                    # HUD and text-screen renderers
└── data                  # property loading & spawn-info value objects
```

### Entity hierarchy

```mermaid
classDiagram
    class GameEntity {
        +update()
        +render()
        +shouldBeRemoved(screenHeight) bool
    }
    class MovingEntity
    class Player
    class EnemyShip
    class Projectile
    class PowerUp

    GameEntity <|-- MovingEntity
    GameEntity <|-- Player
    MovingEntity <|-- EnemyShip
    MovingEntity <|-- Projectile
    MovingEntity <|-- PowerUp
    EnemyShip <|-- RegularEnemy
    EnemyShip <|-- StrafingEnemy
    EnemyShip <|-- ShootingEnemy
    EnemyShip <|-- BossEnemy
    Projectile <|-- PlayerProjectile
    Projectile <|-- EnemyProjectile
    PlayerProjectile <|-- HomingProjectile
    PowerUp <|-- ShieldPowerUp
    PowerUp <|-- LifePowerUp
    PowerUp <|-- CooldownPowerUp
    PowerUp <|-- EnginePowerUp
```

### Design patterns used

- **Template method** — `MovingEntity` defines the default fall-and-prune
  behaviour; subclasses override only what differs (e.g. `PlayerProjectile`
  moves up, `Explosion` is removed by timer).
- **Strategy / polymorphism** — `PowerUp.applyTo(Player)` / `expire(Player)`
  replace a type `switch` with per-type behaviour.
- **Factory (enum-as-factory)** — `EnemyType` / `PowerUpType` construct the
  right subclass for a given data entry.
- **State** — `GameScreen` implementations return the next `ScreenState`, and
  `ScreenManager` performs the transition.

---

## Getting started

### Prerequisites

- JDK 21+
- Maven 3.9+

The BAGEL library is bundled and pre-installed into a project-local Maven
repository (`local-maven-repo/`), so **no manual jar installation is required**.

### Run from source

```bash
mvn compile exec:java -Dexec.mainClass=game.ShadowAliens
```

or simply run `game.ShadowAliens` from your IDE with the working directory set
to the project root.

> On macOS, LWJGL needs the JVM flag `-XstartOnFirstThread`.

### Build a runnable jar

```bash
mvn clean package
java -jar target/shadow-aliens.jar   # run from the project root so res/ and gameData.properties resolve
```

### Run the tests

```bash
mvn test
```

### Use a custom data file

```bash
java -DgameData=/absolute/path/to/gameData.properties -jar target/shadow-aliens.jar
```

If the data file is missing or unreadable the program prints
`Error with {file path}` and exits with status `-1`.

---

## Controls

| Key        | Action                                             |
|------------|----------------------------------------------------|
| `SPACE`    | Start game / shoot / play again                    |
| `A` / `D`  | Move left / right                                  |
| `1`–`4`    | Switch weapon (cannon / spread / laser / homing)   |
| `ESC`      | Pause / unpause                                    |
| `G` / `F`  | Speed up / slow down the simulation (dev mode)     |
| `I`        | Toggle invincibility (dev mode)                    |
| `N`        | Skip to next wave (dev mode)                        |
| `R`        | Restart back to the Start Screen                   |

---

## Testing

The suite runs headless in CI and covers the following parts of the game.

- `ScoreManager` — scoring rules and the zero-floor hit penalty
- `TimeScaleController` — speed multipliers and slow-motion frame skipping
- `WaveManager` / `Wave` — wave progression and completion
- `GameDataLoader` — property parsing and arrival-time sorting
- `HighScoreManager` — leaderboard sorting, capping, persistence, corrupt-file recovery
- `Weapon` — per-weapon fire-rate rules and number-key selection mapping
- `GameDataUtils`, `EnemyType`, `PowerUpType`, spawn-info value objects

```bash
mvn test   # 49 tests
```

---

## Roadmap

- [x] Persistent local high-score leaderboard
- [x] Multiple weapon types (spread / laser / homing projectiles)
- [x] Boss wave with a multi-hit health pool and a bullet-fan attack
- [ ] On-screen boss health bar
- [ ] Sound effects and background music
- [ ] Endless mode with procedurally generated waves

---

## Acknowledgements

- BAGEL game library (University of Melbourne, SWEN20003).
- Google Java Style Guide for naming and formatting conventions.

This project began as SWEN20003 Project 2 and was subsequently extended for a
personal portfolio.
