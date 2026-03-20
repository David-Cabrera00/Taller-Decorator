package rpgdecorator;

public abstract class HeroDecorator implements Hero {

    protected final Hero hero;

    public HeroDecorator(Hero hero) {
        this.hero = hero;
    }

    @Override
    public String getName() {
        return hero.getName();
    }

    @Override
    public String getDescription() {
        return hero.getDescription();
    }

    @Override
    public int getHealth() {
        return hero.getHealth();
    }

    @Override
    public int getAttack() {
        return hero.getAttack();
    }

    @Override
    public int getDefense() {
        return hero.getDefense();
    }

    @Override
    public int getMagic() {
        return hero.getMagic();
    }

    @Override
    public int getSpeed() {
        return hero.getSpeed();
    }
}