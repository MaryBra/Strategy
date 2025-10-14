import java.util.*;
interface Weapon {
    String getName();
    int getBaseDamage();
    int getManaCost();
    boolean canEquip(Character user);

    void attack(Character user, List<Character> targets, Battle battle);
}

abstract class Character {
    String name;
    int maxHp;
    int hp;
    int maxMana;
    int mana;
    int strength;
    int dexterity;
    int intelligence;
    Weapon weapon; // Strategy
    List<StatusEffect> activeEffects = new ArrayList<>();

    Random rnd = new Random();

    public Character(String name, int hp, int mana, int str, int dex, int intl) {
        this.name = name;
        this.maxHp = hp;
        this.hp = hp;
        this.maxMana = mana;
        this.mana = mana;
        this.strength = str;
        this.dexterity = dex;
        this.intelligence = intl;
    }

    public void equip(Weapon w) {
        if (w.canEquip(this)) {
            this.weapon = w;
            System.out.println(name + " equipou " + w.getName());
        } else {
            System.out.println(name + " não atende requisitos para equipar " + w.getName());
        }
    }

    public boolean isAlive() { return hp > 0; }

    public void applyEffect(StatusEffect e) {
        System.out.println(name + " recebeu efeito: " + e.getName());
        activeEffects.add(e);
        e.onApply(this);
    }

    public void processEffects() {
        Iterator<StatusEffect> it = activeEffects.iterator();
        while (it.hasNext()) {
            StatusEffect e = it.next();
            e.onTurn(this);
            e.duration--;
            if (e.duration <= 0) {
                e.onExpire(this);
                it.remove();
            }
            if (!isAlive()) break;
        }
    }

    public void takeDamage(int dmg) {
        int finalDmg = dmg;
        finalDmg = applyPassiveDamageReduction(finalDmg);
        hp -= finalDmg;
        if (hp < 0) hp = 0;
        System.out.println(name + " recebeu " + finalDmg + " de dano. (HP=" + hp + "/" + maxHp + ")");
    }

    protected int applyPassiveDamageReduction(int incoming) {
        return incoming;
    }

    public void regainMana(int amount) {
        mana = Math.min(maxMana, mana + amount);
        System.out.println(name + " recuperou " + amount + " mana. (Mana=" + mana + "/" + maxMana + ")");
    }

    public void startTurn(Battle battle) {
    }

    public void endTurn(Battle battle) {
    }

    public void attackTurn(List<Character> enemies, Battle battle) {
        for (StatusEffect e : activeEffects) {
            if (e instanceof StunEffect && ((StunEffect) e).isStunned()) {
                System.out.println(name + " está atordoado e perde o turno!");
                return;
            }
        }

        if (weapon == null) {
            System.out.println(name + " não tem arma equipada e dá um soco fraco.");
            Character target = battle.chooseTarget(this, enemies);
            if (target != null) target.takeDamage(2);
            return;
        }

        // Use weapon strategy
        weapon.attack(this, enemies, battle);
    }
}

class Warrior extends Character {
    public Warrior(String name) { super(name, 120, 50, 15, 8, 5); }

    @Override
    protected int applyPassiveDamageReduction(int incoming) {
        int reduced = (int) Math.round(incoming * 0.8);
        return reduced;
    }
}

class Archer extends Character {
    public Archer(String name) { super(name, 90, 80, 8, 15, 7); }

    @Override
    public void takeDamage(int dmg) {
        if (rnd.nextDouble() < 0.25) {
            System.out.println(name + " desviou do ataque! (Esquiva ativa)");
            return;
        }
        super.takeDamage(dmg);
    }
}

class Mage extends Character {
    public Mage(String name) { super(name, 70, 150, 5, 7, 18); }

    @Override
    public void startTurn(Battle battle) {
        regainMana(10);
    }
}

class Paladin extends Character {
    public Paladin(String name) { super(name, 110, 100, 12, 10, 12); }

    @Override
    protected int applyPassiveDamageReduction(int incoming) {
        int reduced = (int) Math.round(incoming * 0.9);
        return reduced;
    }
}

abstract class StatusEffect {
    String name;
    int duration;

    public StatusEffect(String name, int duration) { this.name = name; this.duration = duration; }

    public String getName() { return name; }

    public void onApply(Character target) {}
    public void onTurn(Character target) {}
    public void onExpire(Character target) {}
}

class BleedEffect extends StatusEffect {
    int damagePerTurn;
    public BleedEffect(int dmg, int turns) { super("Sangramento", turns); this.damagePerTurn = dmg; }
    @Override
    public void onTurn(Character target) {
        System.out.println(target.name + " sofre " + damagePerTurn + " de sangramento.");
        target.takeDamage(damagePerTurn);
    }
}

class BurnEffect extends StatusEffect {
    int damagePerTurn;
    public BurnEffect(int dmg, int turns) { super("Queimadura", turns); this.damagePerTurn = dmg; }
    @Override
    public void onTurn(Character target) {
        System.out.println(target.name + " sofre " + damagePerTurn + " de queimadura.");
        target.takeDamage(damagePerTurn);
    }
}

class StunEffect extends StatusEffect {
    boolean stunned = true;
    public StunEffect(int turns) { super("Atordoado", turns); }
    public boolean isStunned() { return stunned; }
    @Override
    public void onApply(Character target) {
        System.out.println(target.name + " está atordoado e pode perder o turno.");
    }
    @Override
    public void onTurn(Character target) {
    }
    @Override
    public void onExpire(Character target) {
        System.out.println(target.name + " deixa de estar atordoado.");
    }
}

abstract class BaseWeapon implements Weapon {
    String name;
    int baseDamage;
    int manaCost;

    public BaseWeapon(String name, int baseDamage, int manaCost) {
        this.name = name; this.baseDamage = baseDamage; this.manaCost = manaCost;
    }

    public String getName() { return name; }
    public int getBaseDamage() { return baseDamage; }
    public int getManaCost() { return manaCost; }

    protected int computeCriticalDamage(Character user, int damage) {
        double critChance = 0.10 + (user.dexterity / 500.0);
        if (Math.random() < critChance) {
            double mult = 1.5 + Math.random();
            int critDmg = (int)Math.round(damage * mult);
            System.out.println("CRÍTICO! dano alterado de " + damage + " para " + critDmg);
            return critDmg;
        }
        return damage;
    }
}

class LongSword extends BaseWeapon {
    public LongSword() { super("Espada Longa", 15, 0); }

    public boolean canEquip(Character user) { return user.strength >= 10; }

    public void attack(Character user, List<Character> targets, Battle battle) {
        Character target = battle.chooseTarget(user, targets);
        if (target == null) return;

        int dmg = getBaseDamage() + (user.strength / 2);
        dmg = computeCriticalDamage(user, dmg);
        System.out.println(user.name + " ataca com " + getName() + " em " + target.name + " por " + dmg + " dano.");
        target.takeDamage(dmg);

        if (Math.random() < 0.30) {
            target.applyEffect(new BleedEffect(5, 3));
        }
    }
}

class ElvenBow extends BaseWeapon {
    public ElvenBow() { super("Arco Élfico", 12, 15); }

    public boolean canEquip(Character user) { return user.dexterity >= 8; }

    public void attack(Character user, List<Character> targets, Battle battle) {
        if (user.mana < getManaCost()) {
            System.out.println(user.name + " não tem mana suficiente para ativar o efeito do Arco (custo " + getManaCost() + ") — fará ataque básico.");
            Character t = battle.chooseTarget(user, targets);
            if (t != null) t.takeDamage(getBaseDamage() + (user.dexterity / 2));
            return;
        }

        // consume mana and hit all enemies
        user.mana -= getManaCost();
        System.out.println(user.name + " usa Chuva de Flechas (custa " + getManaCost() + " mana)!");
        int dmg = getBaseDamage() + (user.dexterity / 3);
        dmg = computeCriticalDamage(user, dmg);
        for (Character t : targets) {
            if (t.isAlive()) {
                System.out.println("- Flecha atinge " + t.name + " por " + dmg + " dano.");
                t.takeDamage(dmg);
            }
        }
    }
}

class ArcaneStaff extends BaseWeapon {
    public ArcaneStaff() { super("Cajado Arcano", 8, 25); }

    public boolean canEquip(Character user) { return user.intelligence >= 12; }

    public void attack(Character user, List<Character> targets, Battle battle) {
        if (user.mana < getManaCost()) {
            System.out.println(user.name + " não tem mana suficiente para Bola de Fogo; realiza golpe fraco.");
            Character t = battle.chooseTarget(user, targets);
            if (t != null) t.takeDamage(getBaseDamage() + (user.intelligence / 3));
            return;
        }

        user.mana -= getManaCost();
        Character target = battle.chooseTarget(user, targets);
        if (target == null) return;
        int dmg = getBaseDamage() + (user.intelligence / 2);
        dmg = computeCriticalDamage(user, dmg);
        System.out.println(user.name + " conjura Bola de Fogo em " + target.name + " por " + dmg + " dano.");
        target.takeDamage(dmg);
        target.applyEffect(new BurnEffect(10, 2));
    }
}

class WarAxe extends BaseWeapon {
    public WarAxe() { super("Machado de Guerra", 18, 5); }

    public boolean canEquip(Character user) { return user.strength >= 15; }

    public void attack(Character user, List<Character> targets, Battle battle) {
        Character target = battle.chooseTarget(user, targets);
        if (target == null) return;
        if (user.mana >= getManaCost()) {
            user.mana -= getManaCost();
            System.out.println(user.name + " usa Golpe Esmagador (custa " + getManaCost() + " mana).");
        }
        int dmg = getBaseDamage() + (user.strength / 2);
        dmg = computeCriticalDamage(user, dmg);
        target.takeDamage(dmg);
        if (Math.random() < 0.25) {
            target.applyEffect(new StunEffect(1));
        }
    }
}

class ShadowDagger extends BaseWeapon {
    public ShadowDagger() { super("Adaga Sombria", 10, 10); }

    public boolean canEquip(Character user) { return user.dexterity >= 12; }

    public void attack(Character user, List<Character> targets, Battle battle) {
        Character target = battle.chooseTarget(user, targets);
        if (target == null) return;

        boolean enemyUnaware = battle.isTargetUnaware(user, target);
        int dmg;
        if (enemyUnaware) {
            dmg = getBaseDamage() * 3;
            System.out.println(user.name + " executa Ataque Furtivo em " + target.name + "! (Dano triplo)");
        } else {
            dmg = getBaseDamage() + (user.dexterity / 2);
        }
        dmg = computeCriticalDamage(user, dmg);
        target.takeDamage(dmg);
    }
}

class HolyMace extends BaseWeapon {
    public HolyMace() { super("Martelo Sagrado", 14, 20); }

    public boolean canEquip(Character user) { return user.strength >= 10 && user.intelligence >= 10; }

    public void attack(Character user, List<Character> targets, Battle battle) {
        if (user.mana < getManaCost()) {
            System.out.println(user.name + " não tem mana para usar o Martelo Sagrado; ataca normalmente.");
            Character t = battle.chooseTarget(user, targets);
            if (t != null) t.takeDamage(getBaseDamage() + (user.strength / 3));
            return;
        }
        user.mana -= getManaCost();
        Character target = battle.chooseTarget(user, targets);
        if (target == null) return;
        int dmg = getBaseDamage() + (user.strength / 2);
        dmg = computeCriticalDamage(user, dmg);
        System.out.println(user.name + " golpeia com Martelo Sagrado em " + target.name + " causando " + dmg + " dano e cura levemente.");
        target.takeDamage(dmg);
        int heal = (int)Math.round(dmg * 0.3);
        user.hp = Math.min(user.maxHp, user.hp + heal);
        System.out.println(user.name + " recupera " + heal + " HP. (HP=" + user.hp + "/" + user.maxHp + ")");
    }
}

class Battle {
    List<Character> teamA; // players
    List<Character> teamB; // enemies
    int turnNumber = 1;

    public Battle(List<Character> a, List<Character> b) { this.teamA = a; this.teamB = b; }

    public Character chooseTarget(Character attacker, List<Character> candidates) {
        for (Character c : candidates) if (c.isAlive()) return c;
        return null;
    }

    public boolean isTargetUnaware(Character attacker, Character target) {
        return target.activeEffects.isEmpty() && target.hp == target.maxHp;
    }

    public void swapWeapon(Character c, Weapon w) {
        c.equip(w);
    }

    public void run() {
        System.out.println("--- BATALHA INICIADA ---");
        while (teamAlive(teamA) && teamAlive(teamB)) {
            System.out.println("\n-- Turno " + turnNumber + " --");
            takeTurnGroup(teamA, teamB);
            if (!teamAlive(teamB)) break;
            takeTurnGroup(teamB, teamA);
            turnNumber++;
        }
        if (teamAlive(teamA)) System.out.println("Time A venceu!"); else System.out.println("Time B venceu!");
    }

    private void takeTurnGroup(List<Character> group, List<Character> opponents) {
        for (Character c : group) {
            if (!c.isAlive()) continue;
            System.out.println("\n[Turno de " + c.name + "]");
            c.startTurn(this);
            c.processEffects();
            if (!c.isAlive()) continue;
            if (!teamAlive(opponents)) break;
            c.attackTurn(opponents, this);
            c.endTurn(this);
        }
    }

    private boolean teamAlive(List<Character> team) {
        for (Character c : team) if (c.isAlive()) return true;
        return false;
    }
}

public class Main {
    public static void main(String[] args) {
        Warrior w = new Warrior("Gorim");
        Archer a = new Archer("Linwe");
        Mage m = new Mage("Eldin");
        Paladin p = new Paladin("Sir Ael");

        Warrior enemy1 = new Warrior("Bárbaro");
        Archer enemy2 = new Archer("Rastejante");

        Weapon sword = new LongSword();
        Weapon bow = new ElvenBow();
        Weapon staff = new ArcaneStaff();
        Weapon axe = new WarAxe();
        Weapon dagger = new ShadowDagger();
        Weapon holy = new HolyMace();

        w.equip(sword);
        a.equip(bow);
        m.equip(staff);
        p.equip(holy);

        enemy1.equip(axe);
        enemy2.equip(dagger);

        List<Character> teamA = Arrays.asList(w, a, m, p);
        List<Character> teamB = Arrays.asList(enemy1, enemy2);

        Battle battle = new Battle(teamA, teamB);

        battle.run();
    }
}
