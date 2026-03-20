package rpgdecorator;

public class BaseHero implements Hero {

    private final String name;

    public BaseHero(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDescription() {
        return "Base Hero";
    }

    @Override
    public int getHealth() {
        return 120;
    }

    @Override
    public int getAttack() {
        return 18;
    }

    @Override
    public int getDefense() {
        return 12;
    }

    @Override
    public int getMagic() {
        return 10;
    }

    @Override
    public int getSpeed() {
        return 10;
    }
}