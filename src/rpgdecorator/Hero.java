package rpgdecorator;

public interface Hero {
    String getName();
    String getDescription();
    int getHealth();
    int getAttack();
    int getDefense();
    int getMagic();
    int getSpeed();

    default int getPowerScore() {
        return (getHealth() / 5) + (getAttack() * 2) + (getDefense() * 2) + (getMagic() * 2) + getSpeed();
    }
}