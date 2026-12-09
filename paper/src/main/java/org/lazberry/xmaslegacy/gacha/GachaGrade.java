package org.lazberry.xmaslegacy.gacha;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

@Getter
public enum GachaGrade {
    NORMAL("&7&l", "일반", 50),
    RARE("&a&l", "희귀", 30),
    MYTHIC("&c&l", "신화", 12),
    LEGENDARY("&e&l", "전설", 6),
    ULTIMATE("", "<#A800FF>&lU<#B900F2>&lL<#CA00E5>&lT<#DB00D8>&lI<#EC00CB>&lM<#FD00BE>&lA<#FF00B1>&lT<#FF00A4>&lE", 2);

    private final @NotNull @Getter String color;
    private final @NotNull @Getter String key;
    /** Share of draws that land on this grade, unless gacha-settings.yml sets grade-chance.&lt;GRADE&gt;. */
    private final @Getter double defaultChance;

    GachaGrade(@NotNull String color, @NotNull String key, double defaultChance) {
        this.color = color;
        this.key = key;
        this.defaultChance = defaultChance;
    }
}
