package dev.furaito;

/** Short descriptions shown in the menu when the mouse is over a module. */
public final class Info {
    public static String of(Module module) {
        return switch (module) {
            case CROSSHAIR -> "Свой прицел вместо обычного";
            case HIT_MARKER -> "Крестик у прицела, когда попал";
            case PARTICLES -> "Частицы при ударе по цели";
            case TARGET_ESP -> "Подсвечивает цель, на которую смотришь или бьёшь";
            case HITBOXES -> "Цветные рамки вокруг существ";
            case NO_RENDER -> "Убирает лишнее с экрана";
            case KILL_EFFECT -> "Эффект, когда цель умирает после твоего удара";
            case SWING -> "Другие анимации удара";
            case HANDS -> "Положение и размер рук";
            case JUMP_CIRCLES -> "Кольца под ногами при прыжке";
            case FULL_BRIGHT -> "Видно в темноте";
            case TRAIL -> "След из частиц за тобой";
            case SNOW -> "Падающий снег вокруг";
            case CUSTOM_TIME -> "Своё время суток, только у тебя";
            case PETS -> "Питомец, который бегает за тобой";
            case ATMOSPHERE -> "Светлячки, лепестки и другое в воздухе";
            case SKY -> "Перекрашивает небо";
            case FOG -> "Цвет и густота тумана";
            case WATERMARK -> "Надпись в углу, состав настраивается";
            case KEYSTROKES -> "Показывает нажатые клавиши";
            case TARGET -> "Имя и здоровье цели";
            case EFFECTS -> "Список эффектов и их время";
            case COORDS -> "Координаты и направление";
            case SPEED -> "Твоя скорость в блоках за секунду";
            case CLOCK -> "Настоящее время";
            case CPS -> "Кликов в секунду";
            case ARMOR -> "Броня и её прочность";
            case BIND_LIST -> "Список твоих биндов";
            case ZOOM -> "Приближение, пока зажата C";
            case AUTO_SPRINT -> "Бег без зажатой клавиши спринта";
            case SOUNDS -> "Звуки меню и переключения модулей";
            case OPTIMIZER -> "Выключает облака и тени ради FPS";
            case SMOOTH_F5 -> "Камера плавно отъезжает при F5";
            case SMOOTH_TAB -> "Список игроков плавно выезжает";
        };
    }

    /** What a cosmetic item looks like; the order matches Cosmetics.Category.items. */
    public static String of(Cosmetics.Category category, int item) {
        return switch (category) {
            case HAT -> new String[]{"Высокая шляпа с лентой", "Корона с зубцами", "Светящееся кольцо над головой",
                    "Кошачьи ушки", "Колпак волшебника", "Кепка с козырьком", "Широкополая шляпа", "Рожки",
                    "Новогодняя шапка", "Наушники поверх головы", "Плоская конусная шляпа"}[item];
            case GLASSES -> new String[]{"Очки в оправе", "Тёмные стёкла", "Одно стекло на цепочке",
                    "Сплошная полоса на глаза", "Красное и синее стекло", "Очки из квадратиков"}[item];
            case BACK -> new String[]{"Рюкзак с карманом", "Крылья, которые машут", "Тёмные крылья с перепонками",
                    "Меч наискосок за спиной", "Два баллона с огнём", "Щит за спиной"}[item];
            case CAPE -> new String[]{"Одноцветный плащ", "Плащ с белой полосой", "Темнеет к низу",
                    "Плащ с рваным краем", "Полосы, развевается как флаг"}[item];
            case SHOULDER -> new String[]{"Птичка на плече", "Дрон парит рядом", "Котёнок на плече",
                    "Маленький призрак", "Кубик со спутниками"}[item];
        };
    }
}
