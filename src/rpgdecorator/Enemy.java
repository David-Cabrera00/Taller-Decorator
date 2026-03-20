package rpgdecorator;

public class Enemy {

    private final String name;
    private final int health;
    private final int attack;
    private final int defense;
    private final int magic;
    private final int speed;

    public Enemy(String name, int health, int attack, int defense, int magic, int speed) {
        this.name = name;
        this.health = health;
        this.attack = attack;
        this.defense = defense;
        this.magic = magic;
        this.speed = speed;
    }

    public String getName() {
        return name;
    }

    public int getHealth() {
        return health;
    }

    public int getAttack() {
        return attack;
    }

    public int getDefense() {
        return defense;
    }

    public int getMagic() {
        return magic;
    }

    public int getSpeed() {
        return speed;
    }

    public static Enemy fromKey(String key) {
        if ("goblin".equalsIgnoreCase(key)) {
            return new Enemy("Goblin Scout", 90, 16, 8, 4, 12);
        }
        if ("orc".equalsIgnoreCase(key)) {
            return new Enemy("Orc Warrior", 140, 22, 14, 6, 8);
        }
        if ("dragon".equalsIgnoreCase(key)) {
            return new Enemy("Ancient Dragon", 220, 30, 20, 18, 14);
        }
        return new Enemy("Goblin Scout", 90, 16, 8, 4, 12);
    }
}