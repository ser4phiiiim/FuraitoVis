package dev.neko;

public enum Module {
    CROSSHAIR("Crosshair", Tab.VISUALS, true,
            new Setting("Вид", 0, "Крест", "Точка", "Круг", "Уголки"),
            new Setting("Размер", 1, "Мелкий", "Средний", "Крупный")),
    HIT_MARKER("Hit Marker", Tab.VISUALS, true),
    PARTICLES("Particles", Tab.VISUALS, true,
            new Setting("Тип", 0, "Цвет клиента", "Крит", "Сердца", "Огонь", "Тотем"),
            new Setting("Количество", 1, "Мало", "Средне", "Много")),
    TARGET_ESP("TargetESP", Tab.VISUALS, false,
            new Setting("Вид", 0, "Кольцо", "Два кольца", "Уголки", "Кометы", "Спираль", "Кристаллы", "Захват", "Орбиты", "Столб", "Печать", "Сердца"),
            new Setting("Скорость", 1, "Медленно", "Обычно", "Быстро")),
    HITBOXES("Hitboxes", Tab.VISUALS, false,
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
    KILL_EFFECT("Kill Effect", Tab.VISUALS, true,
            new Setting("Вид", 0, "Взрыв", "Молния", "Душа", "Сердца", "Тотем", "Спираль", "Фейерверк", "Кольца", "Чёрная дыра Plus")),
    SWING("Swing Animations", Tab.VISUALS, false,
            new Setting("Анимация", 0, "Взмах", "Вращение", "Тычок", "Опускание"),
            new Setting("Когда", 0, "Всегда", "С оружием")),
    HANDS("Hands", Tab.VISUALS, false,
            new Setting("Рука", 0, "Обе", "Правая", "Левая"),
            new Setting("В сторону", 3, "-3", "-2", "-1", "0", "+1", "+2", "+3"),
            new Setting("Высота", 3, "-3", "-2", "-1", "0", "+1", "+2", "+3"),
            new Setting("Ближе или дальше", 3, "-3", "-2", "-1", "0", "+1", "+2", "+3"),
            new Setting("Размер", 2, "70%", "85%", "100%", "115%", "130%")),

    GLASS_HANDS("Hand Shader", Tab.VISUALS, false,
            new Setting("Сила", 1, "Слабая", "Средняя", "Сильная"),
            new Setting("Стиль", 0, "Стекло", "Жидкость", "Неон", "Радуга", "Галактика Plus")),
    SKY_SHADER("Sky Shader", Tab.WORLD, false,
            new Setting("Небо", 0, "Аврора", "Синтвейв", "Радуга", "Галактика Plus", "Закат", "Туманность",
                    "Матрица", "Кровавая луна", "Океан", "Гроза")),
    CUSTOM_FONT("Custom Font", Tab.UTILS, true,
            new Setting("Шрифт", 0, "Montserrat", "Unbounded Light", "Google Sans")),
    CUSTOM_MENUS("Custom Menus", Tab.UTILS, true,
            new Setting("Видео без Sodium", 1, "Нет", "Да")),
    DISCORD("Discord RPC", Tab.UTILS, true),
    AUTO_UPDATE("Auto Update", Tab.UTILS, true,
            new Setting("Проверять раз в", 1, "3 мин", "5 мин", "10 мин")),
    GLINT("Enchant Glint", Tab.VISUALS, true,
            new Setting("Стиль", 0, "Аврора", "Цвет клиента", "Радуга", "Огонь", "Лёд", "Звёзды")),
    ANIME_MODEL("Anime Model", Tab.COSMETICS, false,
            new Setting("Персонаж", 0, "Сакура", "Юки", "Неко", "Горничная", "Кицунэ", "Ведьма", "Демонесса",
                    "Ангел", "Ниндзя", "Робот", "Панда", "Зайка (Plus)", "Небесная (Plus)", "Готика (Plus)")),
    DEATH_POINT("Death Point", Tab.WORLD, true),

    JUMP_CIRCLES("Jump Circles", Tab.WORLD, true,
            new Setting("Радиус", 1, "Малый", "Средний", "Большой"),
            new Setting("Колец", 1, "1", "3", "5")),
    FULL_BRIGHT("Full Bright", Tab.WORLD, false),
    TRAIL("Trail", Tab.WORLD, false,
            new Setting("Вид", 0, "Лента", "Две линии", "Искры"),
            new Setting("Длина", 1, "Короткий", "Средний", "Длинный")),
    SNOW("Snow", Tab.WORLD, false,
            new Setting("Количество", 1, "Мало", "Средне", "Много")),
    CUSTOM_TIME("Custom Time", Tab.WORLD, false,
            new Setting("Время", 1, "Утро", "День", "Закат", "Ночь")),
    PETS("Pets", Tab.WORLD, false,
            new Setting("Кто", 0, "Лиса", "Кошка", "Собака")),

    ATMOSPHERE("Atmosphere", Tab.WORLD, false,
            new Setting("Вид", 0, "Светлячки", "Лепестки", "Пепел", "Звёзды", "Сердца", "Пузыри", "Цвет клиента"),
            new Setting("Количество", 1, "Мало", "Средне", "Много"),
            new Setting("Погода", 0, "Нет", "Дождь", "Снег"),
            new Setting("Радиус погоды", 1, "12 б.", "24 б.", "40 б.")),
    SKY("Sky Color", Tab.WORLD, false,
            new Setting("Цвет", 2, "Клиента", "Розовый", "Фиолетовый", "Закат", "Ночной", "Мятный")),
    FOG("Fog", Tab.WORLD, false,
            new Setting("Цвет", 2, "Клиента", "Розовый", "Фиолетовый", "Закат", "Ночной", "Мятный"),
            new Setting("Густота", 0, "Обычная", "Дымка", "Густой", "Очень густой")),

    BLUR_FOG("Distance Blur", Tab.WORLD, false,
            new Setting("Сила", 1, "Слабый", "Средний", "Сильный")),

    WATERMARK("Dynamic Island", Tab.HUD, true,
            new Setting("Название", 1, "Нет", "Да"),
            new Setting("FPS", 1, "Нет", "Да"),
            new Setting("Пинг", 1, "Нет", "Да"),
            new Setting("Ник", 0, "Нет", "Да"),
            new Setting("Время", 0, "Нет", "Да"),
            new Setting("Координаты", 0, "Нет", "Да"),
            new Setting("Сервер", 0, "Нет", "Да"),
            new Setting("Музыка", 1, "Нет", "Да")),
    KEYSTROKES("Keystrokes", Tab.HUD, true),
    TARGET("Target HUD", Tab.HUD, true),
    EFFECTS("Potions", Tab.HUD, false),
    COORDS("Coordinates", Tab.HUD, true),
    SPEED("Speed", Tab.HUD, false),
    CLOCK("Clock", Tab.HUD, false),
    CPS("CPS", Tab.HUD, false),
    ARMOR("Armor", Tab.HUD, true),
    BIND_LIST("Keybinds", Tab.HUD, true),
    INVENTORY_HUD("Inventory HUD", Tab.HUD, false),
    SESSION("Session Info", Tab.HUD, false),
    COOLDOWNS("Cooldowns", Tab.HUD, true),
    NOTIFICATIONS("Notifications", Tab.HUD, true,
            new Setting("Эффекты", 1, "Нет", "Да"),
            new Setting("Откаты", 1, "Нет", "Да"),
            new Setting("Броня", 1, "Нет", "Да")),
    MINIMAP("Minimap", Tab.HUD, true,
            new Setting("Местность", 1, "Нет", "Да"),
            new Setting("Размер", 1, "Мелкая", "Средняя", "Крупная"),
            new Setting("Масштаб", 1, "Близко", "Средне", "Далеко"),
            new Setting("Поворот", 0, "Север сверху", "По взгляду"),
            new Setting("Существа", 0, "Головы", "Точки")),

    ZOOM("Zoom (key C)", Tab.UTILS, true),
    SOUNDS("Client Sound", Tab.UTILS, true,
            new Setting("Громкость", 1, "Тихо", "Средне", "Громко")),
    OPTIMIZER("Optimizer", Tab.UTILS, false,
            new Setting("Мелочь вдали", 1, "Видна", "До 48 б.", "До 24 б."),
            new Setting("FPS в фоне", 1, "Обычный", "30", "10"),
            new Setting("Сундуки, таблички", 1, "Видны", "До 48 б.", "До 32 б."),
            new Setting("Частицы вдали", 1, "Все", "До 24 б.", "До 12 б."),
            new Setting("Лёгкая графика", 1, "Нет", "Да"),
            new Setting("Прорисовка", 0, "Моя", "8 чанков", "6 чанков")),
    SMOOTH_F5("Smooth F5", Tab.UTILS, true,
            new Setting("Скорость", 1, "Медленно", "Обычно", "Быстро")),
    SMOOTH_TAB("Smooth Tab", Tab.UTILS, true,
            new Setting("Скорость", 1, "Медленно", "Обычно", "Быстро")),
    AURA("Aura", Tab.PLUS, false,
            new Setting("Вид", 0, "Искры", "Сердца", "Орбиты"),
            new Setting("Цвет", 1, "Клиента", "Радуга")),
    STEPS("Magic Steps", Tab.PLUS, false,
            new Setting("След", 0, "Сердца", "Звёзды", "Ноты", "Сакура", "Души")),
    HIT_SOUND("Hit Sound", Tab.PLUS, false,
            new Setting("Звук", 0, "Кристалл", "Опыт", "Поп", "Дзынь")),
    RAINBOW("Rainbow Client", Tab.PLUS, false,
            new Setting("Скорость", 1, "Медленно", "Обычно", "Быстро")),
    DAMAGE("Damage Numbers", Tab.PLUS, false),
    STREAK("Kill Streak", Tab.PLUS, false),
    SCOREBOARD("Scoreboard", Tab.HUD, true),
    BOSSBAR("Bossbar", Tab.HUD, true),
    MOTION_BLUR("Motion Blur", Tab.WORLD, false,
            new Setting("Вид", 0, "Мягкий", "Кино", "Шлейф", "Скорость"));

    public enum Tab {
        VISUALS("Visuals"), WORLD("World"), HUD("HUD"), UTILS("Utilities"), PLUS("Neko+"), COSMETICS("Cosmetics");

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

    /** Switched on, and for the Neko+ tab also paid for. */
    public boolean active() {
        return enabled && (tab != Tab.PLUS || Cloud.plus);
    }

    /** Color for the sky and fog options. */
    public static int paint(int option) {
        return switch (option) {
            case 1 -> 0xF59AC6;
            case 2 -> 0x6B4FD8;
            case 3 -> 0xF28B50;
            case 4 -> 0x0B1030;
            case 5 -> 0x8FE8CF;
            default -> Config.rgb();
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
