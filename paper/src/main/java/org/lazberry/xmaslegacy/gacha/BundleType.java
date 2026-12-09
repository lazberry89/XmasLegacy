package org.lazberry.xmaslegacy.gacha;

import lombok.Getter;

/** Each bundle is one grade: items put in a bundle are of its grade, and opening it draws from its grade and below. */
@Getter
public enum BundleType {
    NORMAL("일반 치장", GachaGrade.NORMAL),
    HIGH_END("고급 치장", GachaGrade.RARE),
    CHROMATIC_BUNDLE("크로마틱 번들", GachaGrade.MYTHIC),
    CHROMATIC_CHEST("고급 크로마틱 상자", GachaGrade.LEGENDARY),
    CHROMATIC_BOX("크로마틱 히든", GachaGrade.ULTIMATE);

    private final String kor;
    private final GachaGrade grade;

    BundleType(String kor, GachaGrade grade) {
        this.kor = kor;
        this.grade = grade;
    }

    public static BundleType of(GachaGrade grade) {
        for (BundleType t : values()) if (t.grade == grade) return t;
        throw new IllegalArgumentException("No bundle for " + grade);
    }
}
