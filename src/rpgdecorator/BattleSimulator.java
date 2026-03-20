package rpgdecorator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class BattleSimulator {

    private BattleSimulator() {
    }

    public static BattleResult simulate(Hero hero, Enemy enemy) {
        Random random = new Random();

        int heroHealth = hero.getHealth();
        int enemyHealth = enemy.getHealth();

        List<BattleEvent> events = new ArrayList<>();
        StringBuilder log = new StringBuilder();

        log.append("Battle started: ")
                .append(hero.getName())
                .append(" vs ")
                .append(enemy.getName())
                .append("\n\n");

        for (int round = 1; round <= 10 && heroHealth > 0 && enemyHealth > 0; round++) {
            log.append("Round ").append(round).append("\n");

            boolean heroFirst = hero.getSpeed() + random.nextInt(4) >= enemy.getSpeed() + random.nextInt(4);

            if (heroFirst) {
                HitResult heroHit = resolveHeroHit(hero, enemy, round, random);

                if (heroHit.missed) {
                    String text = hero.getName() + " attacks but misses!";
                    log.append(text).append("\n");

                    events.add(new BattleEvent(
                            round, "hero", "enemy", 0, heroHealth, enemyHealth, text, false, true
                    ));
                } else {
                    enemyHealth = Math.max(0, enemyHealth - heroHit.damage);

                    String text = hero.getName() + " hits " + enemy.getName() + " for " + heroHit.damage + " damage."
                            + (heroHit.critical ? " CRITICAL HIT!" : "");
                    log.append(text).append(" Enemy HP: ").append(enemyHealth).append("\n");

                    events.add(new BattleEvent(
                            round, "hero", "enemy", heroHit.damage, heroHealth, enemyHealth, text, heroHit.critical, false
                    ));
                }

                if (enemyHealth <= 0) {
                    break;
                }

                HitResult enemyHit = resolveEnemyHit(enemy, hero, round, random);

                if (enemyHit.missed) {
                    String text = enemy.getName() + " attacks but misses!";
                    log.append(text).append("\n\n");

                    events.add(new BattleEvent(
                            round, "enemy", "hero", 0, heroHealth, enemyHealth, text, false, true
                    ));
                } else {
                    heroHealth = Math.max(0, heroHealth - enemyHit.damage);

                    String text = enemy.getName() + " hits " + hero.getName() + " for " + enemyHit.damage + " damage."
                            + (enemyHit.critical ? " CRITICAL HIT!" : "");
                    log.append(text).append(" Hero HP: ").append(heroHealth).append("\n\n");

                    events.add(new BattleEvent(
                            round, "enemy", "hero", enemyHit.damage, heroHealth, enemyHealth, text, enemyHit.critical, false
                    ));
                }
            } else {
                HitResult enemyHit = resolveEnemyHit(enemy, hero, round, random);

                if (enemyHit.missed) {
                    String text = enemy.getName() + " attacks but misses!";
                    log.append(text).append("\n");

                    events.add(new BattleEvent(
                            round, "enemy", "hero", 0, heroHealth, enemyHealth, text, false, true
                    ));
                } else {
                    heroHealth = Math.max(0, heroHealth - enemyHit.damage);

                    String text = enemy.getName() + " hits " + hero.getName() + " for " + enemyHit.damage + " damage."
                            + (enemyHit.critical ? " CRITICAL HIT!" : "");
                    log.append(text).append(" Hero HP: ").append(heroHealth).append("\n");

                    events.add(new BattleEvent(
                            round, "enemy", "hero", enemyHit.damage, heroHealth, enemyHealth, text, enemyHit.critical, false
                    ));
                }

                if (heroHealth <= 0) {
                    break;
                }

                HitResult heroHit = resolveHeroHit(hero, enemy, round, random);

                if (heroHit.missed) {
                    String text = hero.getName() + " attacks but misses!";
                    log.append(text).append("\n\n");

                    events.add(new BattleEvent(
                            round, "hero", "enemy", 0, heroHealth, enemyHealth, text, false, true
                    ));
                } else {
                    enemyHealth = Math.max(0, enemyHealth - heroHit.damage);

                    String text = hero.getName() + " hits " + enemy.getName() + " for " + heroHit.damage + " damage."
                            + (heroHit.critical ? " CRITICAL HIT!" : "");
                    log.append(text).append(" Enemy HP: ").append(enemyHealth).append("\n\n");

                    events.add(new BattleEvent(
                            round, "hero", "enemy", heroHit.damage, heroHealth, enemyHealth, text, heroHit.critical, false
                    ));
                }
            }
        }

        String winner;
        if (heroHealth > enemyHealth) {
            winner = hero.getName();
        } else if (enemyHealth > heroHealth) {
            winner = enemy.getName();
        } else {
            winner = "Draw";
        }

        log.append("Battle finished.\n");
        log.append("Winner: ").append(winner);

        return new BattleResult(winner, log.toString(), heroHealth, enemyHealth, events);
    }

    private static HitResult resolveHeroHit(Hero hero, Enemy enemy, int round, Random random) {
        int missChance = clamp(8 + (enemy.getSpeed() - hero.getSpeed()), 5, 28);
        boolean missed = random.nextInt(100) < missChance;

        if (missed) {
            return new HitResult(0, false, true);
        }

        int damage = hero.getAttack() + (hero.getMagic() / 2) + (hero.getSpeed() / 3) - (enemy.getDefense() / 2);

        if (round % 3 == 0) {
            damage += 4;
        }

        damage = Math.max(5, damage);

        int criticalChance = clamp(12 + (hero.getSpeed() / 2) + (hero.getMagic() / 4) - (enemy.getDefense() / 3), 10, 35);
        boolean critical = random.nextInt(100) < criticalChance;

        if (critical) {
            damage = (int) Math.round(damage * 1.7);
        }

        return new HitResult(damage, critical, false);
    }

    private static HitResult resolveEnemyHit(Enemy enemy, Hero hero, int round, Random random) {
        int missChance = clamp(7 + (hero.getSpeed() - enemy.getSpeed()), 5, 24);
        boolean missed = random.nextInt(100) < missChance;

        if (missed) {
            return new HitResult(0, false, true);
        }

        int damage = enemy.getAttack() + (enemy.getMagic() / 3) - (hero.getDefense() / 2);

        if (round % 2 == 0) {
            damage += 3;
        }

        damage = Math.max(4, damage);

        int criticalChance = clamp(10 + (enemy.getSpeed() / 2) + (enemy.getMagic() / 4) - (hero.getDefense() / 4), 8, 28);
        boolean critical = random.nextInt(100) < criticalChance;

        if (critical) {
            damage = (int) Math.round(damage * 1.6);
        }

        return new HitResult(damage, critical, false);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static class HitResult {
        private final int damage;
        private final boolean critical;
        private final boolean missed;

        private HitResult(int damage, boolean critical, boolean missed) {
            this.damage = damage;
            this.critical = critical;
            this.missed = missed;
        }
    }
}