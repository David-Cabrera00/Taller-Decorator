package rpgdecorator;

public class SpeedBuff extends HeroDecorator {

    public SpeedBuff(Hero hero) {
        super(hero);
    }

    @Override
    public String getDescription() {
        return hero.getDescription() + " + Speed Buff";
    }

    @Override
    public int getSpeed() {
        return hero.getSpeed() + 10;
    }

    @Override
    public int getAttack() {
        return hero.getAttack() + 4;
    }
}