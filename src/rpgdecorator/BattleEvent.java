package rpgdecorator;

public class BattleEvent {

    private final int round;
    private final String attacker;
    private final String target;
    private final int damage;
    private final int heroHealth;
    private final int enemyHealth;
    private final String actionText;
    private final boolean critical;
    private final boolean missed;

    public BattleEvent(int round, String attacker, String target, int damage, int heroHealth, int enemyHealth,
                       String actionText, boolean critical, boolean missed) {
        this.round = round;
        this.attacker = attacker;
        this.target = target;
        this.damage = damage;
        this.heroHealth = heroHealth;
        this.enemyHealth = enemyHealth;
        this.actionText = actionText;
        this.critical = critical;
        this.missed = missed;
    }

    public int getRound() {
        return round;
    }

    public String getAttacker() {
        return attacker;
    }

    public String getTarget() {
        return target;
    }

    public int getDamage() {
        return damage;
    }

    public int getHeroHealth() {
        return heroHealth;
    }

    public int getEnemyHealth() {
        return enemyHealth;
    }

    public String getActionText() {
        return actionText;
    }

    public boolean isCritical() {
        return critical;
    }

    public boolean isMissed() {
        return missed;
    }
}