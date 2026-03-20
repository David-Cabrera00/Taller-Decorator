package rpgdecorator;

public class GuardianBlessing extends HeroDecorator {

    public GuardianBlessing(Hero hero) {
        super(hero);
    }

    @Override
    public String getDescription() {
        return hero.getDescription() + " + Guardian Blessing";
    }

    @Override
    public int getHealth() {
        return hero.getHealth() + 15;
    }

    @Override
    public int getDefense() {
        return hero.getDefense() + 6;
    }

    @Override
    public int getMagic() {
        return hero.getMagic() + 8;
    }
}