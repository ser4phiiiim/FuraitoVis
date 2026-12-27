package dev.furaito;

public enum Module {
    CROSSHAIR("Прицел", Tab.VISUALS, true,
            new Setting("Вид", 0, "Крест", "Точка", "Круг", "Уголки"),
            new Setting("Размер", 1, "Мелкий", "Средний", "Крупный")),
    HIT_MARKER("Маркер удара", Tab.VISUALS, true),
    PARTICLES("Частицы", Tab.VISUALS, true,
            new Setting("Тип", 0, "Цвет клиента", "Крит", "Сердца", "Огонь"),
            new Setting("Количество", 1, "Мало", "Средне", "Много")),
    JUMP_CIRCLES("Круги прыжка", Tab.VISUALS, true,
            new Setting("Радиус", 1, "Малый", "Средний", "Большой"),
            new Setting("Колец", 1, "1", "3", "5")),
    TARGET_ESP("TargetESP", Tab.VISUALS, false,
            new Setting("Вид", 0, "Кольцо", "Два кольца", "Уголки"),
            new Setting("Скорость", 1, "Медленно", "Обычно", "Быстро")),
    HITBOXES("Хитбоксы", Tab.VISUALS, false,
            new Setting("Вид", 1, "Рамка", "Уголки"),
            new Setting("Толщина", 1, "Тонкая", "Средняя", "Толстая"),
            new Setting("Кого", 0, "Всех", "Игроков")),
    NO_RENDER("NoRender", Tab.VISUALS, false,
            new Setting("Огонь на экране", 1, "Показывать", "Убрать"),
            new Setting("Дождь и гроза", 1, "Показывать", "Убрать"),
            new Setting("Тряска от урона", 1, "Показывать", "Убрать"),
            new Setting("Тыква и оверлеи", 0, "Показывать", "Убрать"),
            new Setting("Боссбар", 0, "Показывать", "Убрать"),
            new Setting("Скорборд", 0, "Показывать", "Убрать"),
            new Setting("Иконки эффектов", 0, "Показывать", "Убрать")),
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
    BIND_LIST("Список биндов", Tab.HUD, true),

    ZOOM("Зум (клавиша C)", Tab.UTILS, true),
    AUTO_SPRINT("Авто-спринт", Tab.UTILS, false);

    public enum Tab {
        VISUALS("Визуалы"), HUD("HUD"), UTILS("Утилиты");

        public final String title;

        Tab(String title) { this.title = title; }
    }

    public final String title;
    public final Tab tab;
    public final Setting[] settings;
    public boolean enabled;
    /** GLFW key code that toggles the module, -1 when not bound. */
    public int key = -1;

    Module(String title, Tab tab, boolean enabled, Setting... settings) {
        this.title = title;
        this.tab = tab;
        this.enabled = enabled;
        this.settings = settings;
    }

    public int setting(int i) {
        return settings[i].index;
    }

    /** True when NoRender is on and its option number i says "hide". */
    public static boolean hidden(int i) {
        return NO_RENDER.enabled && NO_RENDER.setting(i) == 1;
    }
}
