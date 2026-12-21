package com.arcanelegacy.item;

public enum WeaponType {
    BLADE("blade", 3f, -1.9f),
    SPEAR("spear", 4f, -2.6f),
    STAFF("staff", 1f, -2.4f);

    public final String id;
    public final float baseDamage;
    public final float attackSpeed;

    WeaponType(String id, float baseDamage, float attackSpeed) {
        this.id = id;
        this.baseDamage = baseDamage;
        this.attackSpeed = attackSpeed;
    }
}
