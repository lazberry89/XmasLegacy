package org.lazberry.xmaslegacy.gacha;

import lombok.Getter;

/**
 * Each bundle is one grade: items put in a bundle are of its grade, and opening it draws from its grade and the one just below.
 * A separate bundle stands outside that: it gives only its own items, all equally likely, and no other bundle gives them.
 */
@Getter
public enum BundleType {
    NORMAL("일반 치장", GachaGrade.NORMAL),
    HIGH_END("고급 치장", GachaGrade.RARE),
    CHROMATIC_BUNDLE("크로마틱 번들", GachaGrade.MYTHIC),
    CHROMATIC_CHEST("고급 크로마틱 상자", GachaGrade.LEGENDARY),
    CHROMATIC_BOX("크로마틱 히든", GachaGrade.ULTIMATE),
    /** The grade is only a placeholder here; it is never shown or drawn by. */
    EQUIPMENT_SKIN("장비 스킨 상자", GachaGrade.MYTHIC, true);

    private final String kor;
    private final GachaGrade grade;
    private final boolean separate;

    BundleType(String kor, GachaGrade grade) {
        this(kor, grade, false);
    }

    BundleType(String kor, GachaGrade grade, boolean separate) {
        this.kor = kor;
        this.grade = grade;
        this.separate = separate;
    }

    /** Whether opening this bundle can give the items of the other one. */
    public boolean gives(BundleType other) {
        if (separate || other.separate) return this == other;
        int below = grade.compareTo(other.grade);
        return below == 0 || below == 1;
    }

    public static BundleType of(GachaGrade grade) {
        for (BundleType t : values()) if (!t.separate && t.grade == grade) return t;
        throw new IllegalArgumentException("No bundle for " + grade);
    }
}
