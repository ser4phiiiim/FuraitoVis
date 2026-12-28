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

    ATMOSPHERE("Atmosphere", Tab.WORLD, false,
            new Setting("Частицы", 0, "Светлячки", "Лепестки", "Пепел", "Души", "Порталы", "Сердца", "Цвет клиента"),
            new Setting("Количество", 1, "Мало", "Средне", "Много")),
    SKY("Цвет неба", Tab.WORLD, false,
            new Setting("Цвет", 2, "Клиента", "Розовый", "Фиолетовый", "Закат", "Ночной", "Мятный")),
    FOG("Туман", Tab.WORLD, false,
            new Setting("Цвет", 2, "Клиента", "Розовый", "Фиолетовый", "Закат", "Ночной", "Мятный"),
            new Setting("Густота", 0, "Обычная", "Дымка", "Густой", "Очень густой")),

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

    HAT("Головные уборы", Tab.COSMETICS, false,
            new Setting("Вид", 0, "Цилиндр", "Корона", "Нимб", "Ушки", "Ведьма", "Санта", "Кепка", "Рога", "Наушники"),
            new Setting("Цвет", 0, "Клиента", "Чёрный", "Белый", "Красный", "Золото")),
    GLASSES("Очки", Tab.COSMETICS, false,
            new Setting("Цвет", 1, "Клиента", "Чёрный", "Белый", "Красный", "Золото"),
            new Setting("Вид", 0, "Обычные", "Тёмные", "Монокль", "3D", "Визор", "Повязка"),
            new Setting("Высота", 4, "-4", "-3", "-2", "-1", "0", "+1", "+2", "+3", "+4")),
    BACKPACK("За спиной", Tab.COSMETICS, false,
            new Setting("Вид", 0, "Рюкзак", "Крылья", "Катана", "Бабочка", "Джетпак", "Щит"),
            new Setting("Цвет", 0, "Клиента", "Чёрный", "Белый", "Красный", "Золото")),

    CAPE("Плащи", Tab.COSMETICS, false,
            new Setting("Цвет", 0, "Клиента", "Чёрный", "Белый", "Красный", "Золото"),
            new Setting("Вид", 0, "Простой", "Полосы", "Самолётик", "Рваный")),
    SHOULDER("На плече", Tab.COSMETICS, false,
            new Setting("Кто", 0, "Птичка", "Дрон", "Котик", "Слайм"),
            new Setting("Цвет", 0, "Клиента", "Чёрный", "Белый", "Красный", "Золото")),

    ZOOM("Зум (клавиша C)", Tab.UTILS, true),
    AUTO_SPRINT("Авто-спринт", Tab.UTILS, false),
    SOUNDS("Client Sound", Tab.UTILS, true,
            new Setting("Громкость", 1, "Тихо", "Средне", "Громко")),
    OPTIMIZER("Optimizer", Tab.UTILS, false),
    SMOOTH_F5("Плавный F5", Tab.UTILS, true,
            new Setting("Скорость", 1, "Медленно", "Обычно", "Быстро")),
    SMOOTH_TAB("Плавный Tab", Tab.UTILS, true,
            new Setting("Скорость", 1, "Медленно", "Обычно", "Быстро"));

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

    /** Color for the sky and fog options. */
    public static int paint(int option) {
        return switch (option) {
            case 1 -> 0xF59AC6;
            case 2 -> 0x6B4FD8;
            case 3 -> 0xF28B50;
            case 4 -> 0x0B1030;
            case 5 -> 0x8FE8CF;
            default -> Config.COLORS[Config.color];
        };
    }

    public int setting(int i) {
        return settings[i].index;
    }

    /** True when NoRender is on and its option number i says "hide". */
    public static boolean hidden(int i) {
        return NO_RENDER.enabled && NO_RENDER.setting(i) == 1;
    }
}
