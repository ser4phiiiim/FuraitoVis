package dev.furaito;

public enum Module {
    CROSSHAIR("Прицел", Tab.VISUALS, true),
    HIT_MARKER("Маркер удара", Tab.VISUALS, true),
    PARTICLES("Частицы", Tab.VISUALS, true),
    JUMP_CIRCLES("Круги прыжка", Tab.VISUALS, true),
    FULL_BRIGHT("Яркость", Tab.VISUALS, false),
    TRAIL("Шлейф", Tab.VISUALS, false),
    CHINA_HAT("Китайская шляпа", Tab.VISUALS, false),
    SNOW("Снежинки", Tab.VISUALS, false),
    KILL_EFFECT("Эффект убийства", Tab.VISUALS, true),
    WATERMARK("FPS и пинг", Tab.HUD, true),
    KEYSTROKES("Клавиши", Tab.HUD, true),
    TARGET("Инфо о цели", Tab.HUD, true),
    EFFECTS("Эффекты", Tab.HUD, false),
    COORDS("Координаты", Tab.HUD, true),
    SPEED("Скорость", Tab.HUD, false),
    CLOCK("Часы", Tab.HUD, false),
    CPS("CPS", Tab.HUD, false),
    ARMOR("Броня", Tab.HUD, true),
    ZOOM("Зум (клавиша C)", Tab.UTILS, true),
    AUTO_SPRINT("Авто-спринт", Tab.UTILS, false);

    public enum Tab {
        VISUALS("Визуалы"), HUD("HUD"), UTILS("Утилиты");

        public final String title;

        Tab(String title) { this.title = title; }
    }

    public final String title;
    public final Tab tab;
    public boolean enabled;

    Module(String title, Tab tab, boolean enabled) {
        this.title = title;
        this.tab = tab;
        this.enabled = enabled;
    }
}
