package dev.furaito;

public enum Module {
    CROSSHAIR("Прицел", Tab.VISUALS, true,
            new Setting("Вид", 0, "Крест", "Точка", "Круг", "Уголки"),
            new Setting("Размер", 1, "Мелкий", "Средний", "Крупный")),
    HIT_MARKER("Маркер удара", Tab.VISUALS, true),
    PARTICLES("Частицы", Tab.VISUALS, true,
            new Setting("Тип", 0, "Цвет клиента", "Крит", "Сердца", "Огонь"),
            new Setting("Количество", 1, "Мало", "Средне", "Много")),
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
    KILL_EFFECT("Эффект убийства", Tab.VISUALS, true),
    SWING("Swing Animations", Tab.VISUALS, false,
            new Setting("Анимация", 0, "Взмах", "Вращение", "Тычок", "Опускание"),
            new Setting("Когда", 0, "Всегда", "С оружием")),
    HANDS("Hands", Tab.VISUALS, false,
            new Setting("Рука", 0, "Обе", "Правая", "Левая"),
            new Setting("В сторону", 3, "-3", "-2", "-1", "0", "+1", "+2", "+3"),
            new Setting("Высота", 3, "-3", "-2", "-1", "0", "+1", "+2", "+3"),
            new Setting("Ближе или дальше", 3, "-3", "-2", "-1", "0", "+1", "+2", "+3"),
            new Setting("Размер", 2, "70%", "85%", "100%", "115%", "130%")),

    JUMP_CIRCLES("Круги прыжка", Tab.WORLD, true,
            new Setting("Радиус", 1, "Малый", "Средний", "Большой"),
            new Setting("Колец", 1, "1", "3", "5")),
    FULL_BRIGHT("Яркость", Tab.WORLD, false),
    TRAIL("Шлейф", Tab.WORLD, false),
    CHINA_HAT("Китайская шляпа", Tab.WORLD, false),
    SNOW("Снежинки", Tab.WORLD, false),
    CUSTOM_TIME("Своё время", Tab.WORLD, false,
            new Setting("Время", 1, "Утро", "День", "Закат", "Ночь")),
    PETS("Pets", Tab.WORLD, false,
            new Setting("Кто", 0, "Лиса", "Кошка", "Собака")),

    WATERMARK("Надпись Furaito", Tab.HUD, true,
            new Setting("Название", 1, "Нет", "Да"),
            new Setting("FPS", 1, "Нет", "Да"),
            new Setting("Пинг", 1, "Нет", "Да"),
            new Setting("Ник", 0, "Нет", "Да"),
            new Setting("Время", 0, "Нет", "Да"),
            new Setting("Координаты", 0, "Нет", "Да"),
            new Setting("Сервер", 0, "Нет", "Да")),
    KEYSTROKES("Клавиши", Tab.HUD, true),
    TARGET("Инфо о цели", Tab.HUD, true),
    EFFECTS("Эффекты", Tab.HUD, false),
    COORDS("Координаты", Tab.HUD, true),
    SPEED("Скорость", Tab.HUD, false),
    CLOCK("Часы", Tab.HUD, false),
    CPS("CPS", Tab.HUD, false),
    ARMOR("Броня", Tab.HUD, true),
    BIND_LIST("Список биндов", Tab.HUD, true),

    HAT("Шляпа", Tab.COSMETICS, false,
            new Setting("Вид", 0, "Цилиндр", "Корона", "Нимб", "Ушки"),
            new Setting("Цвет", 0, "Клиента", "Чёрный", "Белый", "Красный", "Золото")),
    GLASSES("Очки", Tab.COSMETICS, false,
            new Setting("Цвет", 1, "Клиента", "Чёрный", "Белый", "Красный", "Золото")),
    BACKPACK("За спиной", Tab.COSMETICS, false,
            new Setting("Вид", 0, "Рюкзак", "Крылья"),
            new Setting("Цвет", 0, "Клиента", "Чёрный", "Белый", "Красный", "Золото")),

    ZOOM("Зум (клавиша C)", Tab.UTILS, true),
    AUTO_SPRINT("Авто-спринт", Tab.UTILS, false),
    SOUNDS("Client Sound", Tab.UTILS, true,
            new Setting("Громкость", 1, "Тихо", "Средне", "Громко")),
    OPTIMIZER("Optimizer", Tab.UTILS, false);

    public enum Tab {
        VISUALS("Визуалы"), WORLD("Мир"), HUD("HUD"), UTILS("Утилиты"), COSMETICS("Косметика");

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
