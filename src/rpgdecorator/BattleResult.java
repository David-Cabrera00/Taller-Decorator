package rpgdecorator;

import java.util.List;

public class BattleResult {

    private final String winner;
    private final String log;
    private final int heroRemainingHealth;
    private final int enemyRemainingHealth;
    private final List<BattleEvent> events;

    public BattleResult(String winner, String log, int heroRemainingHealth, int enemyRemainingHealth, List<BattleEvent> events) {
        this.winner = winner;
        this.log = log;
        this.heroRemainingHealth = heroRemainingHealth;
        this.enemyRemainingHealth = enemyRemainingHealth;
        this.events = events;
    }

    public String getWinner() {
        return winner;
    }

    public String getLog() {
        return log;
    }

    public int getHeroRemainingHealth() {
        return heroRemainingHealth;
    }

    public int getEnemyRemainingHealth() {
        return enemyRemainingHealth;
    }

    public List<BattleEvent> getEvents() {
        return events;
    }
}