package edu.hitsz.application;

public enum HexUpgrade {
    TWIN_WING("双翼交火", "两翼各发一弹并向前汇聚。单发伤害 22，两发全中共 44。"),
    RAPID_FIRE("连发加速", "射击间隔缩短 25%。"),
    RECHARGING_SHIELD("充能护盾", "挡下一发敌弹。连续 15 秒未被敌弹击中后恢复。");

    public final String title;
    public final String description;

    HexUpgrade(String title, String description) {
        this.title = title;
        this.description = description;
    }
}
