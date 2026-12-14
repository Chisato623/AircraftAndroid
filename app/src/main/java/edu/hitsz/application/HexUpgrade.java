package edu.hitsz.application;

public enum HexUpgrade {
    TWIN_WING("双翼交火", "两翼齐射，弹道向前汇聚。"),
    RAPID_FIRE("连发加速", "射击间隔缩短 25%。"),
    RECHARGING_SHIELD("充能护盾", "抵挡一发敌弹。\n15 秒未中弹即恢复。");

    public final String title;
    public final String description;

    HexUpgrade(String title, String description) {
        this.title = title;
        this.description = description;
    }
}
