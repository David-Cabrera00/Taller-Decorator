package rpgdecorator;

public class ShadowBlade extends HeroDecorator {

    public ShadowBlade(Hero hero) {
        super(hero);
    }

    @Override
    public String getDescription() {
        return hero.getDescription() + " + Shadow Blade";
    }

    @Override
    public int getAttack() {
        return hero.getAttack() + 18;
    }

    @Override
    public int getSpeed() {
        return hero.getSpeed() + 5;
    }
}