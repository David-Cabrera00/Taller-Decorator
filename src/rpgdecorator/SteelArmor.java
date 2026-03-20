package rpgdecorator;

public class SteelArmor extends HeroDecorator {

    public SteelArmor(Hero hero) {
        super(hero);
    }

    @Override
    public String getDescription() {
        return hero.getDescription() + " + Steel Armor";
    }

    @Override
    public int getHealth() {
        return hero.getHealth() + 30;
    }

    @Override
    public int getDefense() {
        return hero.getDefense() + 14;
    }

    @Override
    public int getSpeed() {
        return hero.getSpeed() - 1;
    }
}