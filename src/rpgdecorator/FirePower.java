package rpgdecorator;

public class FirePower extends HeroDecorator {

    public FirePower(Hero hero) {
        super(hero);
    }

    @Override
    public String getDescription() {
        return hero.getDescription() + " + Fire Power";
    }

    @Override
    public int getMagic() {
        return hero.getMagic() + 20;
    }

    @Override
    public int getAttack() {
        return hero.getAttack() + 6;
    }
}