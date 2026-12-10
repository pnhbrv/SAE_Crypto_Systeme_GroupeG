/**
 * Caractéristiques des unités 
 * Triangle d'efficacité : Cavalier > Archer > Piquier > Cavalier.
 */
public enum UnitType {
    //        nom         symb  mvt  min  max  dégâts  attaque après déplacement
    CAVALIER("Cavalier", 'C', 4, 1, 1, 5, true),
    ARCHER("Archer",     'A', 2, 1, 3, 6, true),
    PIQUIER("Piquier",   'P', 3, 1, 1, 5, true);

    private final String name;
    private final char symbol;
    private final int maxMove;
    private final int minRange;
    private final int maxRange;
    private final int baseDamage;
    private final boolean attackAfterMove;

    /** Constructeur de l'enum : fixe toutes les caractéristiques d'un type d'unité. */
    UnitType(String name, char symbol, int maxMove, int minRange, int maxRange,
             int baseDamage, boolean attackAfterMove) {
        this.name = name;
        this.symbol = symbol;
        this.maxMove = maxMove;
        this.minRange = minRange;
        this.maxRange = maxRange;
        this.baseDamage = baseDamage;
        this.attackAfterMove = attackAfterMove;
    }

    /** Renvoie le type d'unité contre lequel ce type est efficace (triangle d'efficacité). */
    private UnitType beats() {
        return switch (this) {
            case CAVALIER -> ARCHER;
            case ARCHER -> PIQUIER;
            case PIQUIER -> CAVALIER;
        };
    }

    /** Multiplicateur de dégâts contre un type cible : 1,5 (avantage), 0,5 (désavantage) ou 1,0. */
    public double effectivenessAgainst(UnitType target) {
        if (beats() == target) return 1.5;
        if (target.beats() == this) return 0.5;
        return 1.0;
    }

    /** Nom affichable du type d'unité. */
    public String getName() { return name; }

    /** Lettre représentant l'unité dans le terminal et sur le plateau. */
    public char getSymbol() { return symbol; }

    /** Points de mouvement disponibles par tour. */
    public int getMaxMove() { return maxMove; }

    /** Portée minimale d'attaque (distance de Manhattan). */
    public int getMinRange() { return minRange; }

    /** Portée maximale d'attaque (distance de Manhattan). */
    public int getMaxRange() { return maxRange; }

    /** Dégâts de base, avant efficacité et proportion de PV. */
    public int getBaseDamage() { return baseDamage; }

    /** Indique si l'unité peut attaquer après s'être déplacée dans le même tour. */
    public boolean canAttackAfterMove() { return attackAfterMove; }
}
