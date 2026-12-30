package dev.neko;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.equipment.EquipmentAssetKeys;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;

/**
 * Other looks for swords and armour, one for all of them or one for each material.
 * Only the picture changes: the item itself stays what it was.
 */
public final class Gear {
    private static final String[] SWORDS = {"katana", "crimson_katana", "sakura", "neon", "frost", "flame", "crystal",
            "scythe", "cleaver", "dagger", "abyss", "emerald", "lightning", "candy", "moon", "jade",
            "wooden", "stone", "copper", "iron", "golden", "diamond", "netherite"};
    private static final String[] ARMOR = {"leather", "chainmail", "copper", "iron", "golden", "diamond", "netherite",
            "jade_armor", "neon_armor", "sakura_armor", "void_armor"};
    private static final int VANILLA_SWORDS = 16, VANILLA_ARMOR = 7;

    /** Materials of the items, as their ids start, and their names in the menu. */
    private static final String[] SWORD_KINDS = {"", "wooden", "stone", "copper", "iron", "golden", "diamond", "netherite"};
    private static final String[] SWORD_NAMES = {"Все", "Дерево", "Камень", "Медь", "Железо", "Золото", "Алмаз", "Незерит"};
    private static final String[] ARMOR_KINDS = {"", "leather", "chainmail", "copper", "iron", "golden", "diamond", "netherite"};
    private static final String[] ARMOR_NAMES = {"Все", "Кожа", "Кольчуга", "Медь", "Железо", "Золото", "Алмаз", "Незерит"};

    /** The material the menu is choosing for; 0 is all of them. */
    public static int material;

    public static boolean is(Cosmetics.Category c) {
        return c == Cosmetics.Category.SWORD || c == Cosmetics.Category.ARMOR;
    }

    public static String[] materials(Cosmetics.Category c) {
        return c == Cosmetics.Category.SWORD ? SWORD_NAMES : ARMOR_NAMES;
    }

    private static String key(Cosmetics.Category c, int material) {
        String kind = (c == Cosmetics.Category.SWORD ? SWORD_KINDS : ARMOR_KINDS)[material];
        return "cos." + c.name() + (kind.isEmpty() ? "" : "." + kind);
    }

    /** The look chosen in the menu for the current material; 0 is none. */
    public static int chosen(Cosmetics.Category c) {
        return read(key(c, material), c);
    }

    public static void choose(Cosmetics.Category c, int item) {
        Config.extra.setProperty(key(c, material), String.valueOf(item));
    }

    private static int read(String key, Cosmetics.Category c) {
        try {
            int value = Integer.parseInt(Config.extra.getProperty(key, "0"));
            return value > 0 && value <= c.items.length ? value : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** The material's own choice wins over the choice for all. */
    private static int worn(Cosmetics.Category c, String path) {
        String kind = path.substring(0, Math.max(0, path.indexOf('_')));
        int own = kind.isEmpty() ? 0 : read("cos." + c.name() + "." + kind, c);
        return own > 0 ? own : read("cos." + c.name(), c);
    }

    private static Identifier model(Cosmetics.Category c, int item, String piece) {
        boolean sword = c == Cosmetics.Category.SWORD;
        String name = (sword ? SWORDS : ARMOR)[item - 1];
        boolean vanilla = item > (sword ? VANILLA_SWORDS : 0) && (sword || item <= VANILLA_ARMOR);
        return vanilla ? Identifier.ofVanilla(name + "_" + piece)
                : Identifier.of("neko", sword ? name : name + "_" + piece);
    }

    /** The stack that should be drawn instead of this one: in hands, in the inventory and on the ground. */
    public static ItemStack look(ItemStack stack) {
        if (stack.isEmpty()) return stack;
        boolean sword = stack.isIn(ItemTags.SWORDS);
        if (!sword && !isArmor(stack)) return stack;
        Cosmetics.Category c = sword ? Cosmetics.Category.SWORD : Cosmetics.Category.ARMOR;
        String path = Registries.ITEM.getId(stack.getItem()).getPath();
        int item = worn(c, path);
        if (item == 0) return stack;
        ItemStack copy = stack.copy();
        copy.set(DataComponentTypes.ITEM_MODEL, model(c, item, path.substring(path.lastIndexOf('_') + 1)));
        return copy;
    }

    /** Armour only: not the elytra, pumpkins or heads. */
    private static boolean isArmor(ItemStack stack) {
        return stack.isIn(ItemTags.HEAD_ARMOR) || stack.isIn(ItemTags.CHEST_ARMOR)
                || stack.isIn(ItemTags.LEG_ARMOR) || stack.isIn(ItemTags.FOOT_ARMOR);
    }

    /** The stack to put on our own body: it points at the textures of the chosen set. */
    public static ItemStack onBody(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !isArmor(stack)) return stack;
        int item = worn(Cosmetics.Category.ARMOR, Registries.ITEM.getId(stack.getItem()).getPath());
        EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
        if (item == 0 || equippable == null) return stack;
        String name = ARMOR[item - 1];
        Identifier asset = item <= VANILLA_ARMOR ? Identifier.ofVanilla(name.equals("golden") ? "gold" : name)
                : Identifier.of("neko", name);
        ItemStack copy = stack.copy();
        copy.set(DataComponentTypes.EQUIPPABLE, EquippableComponent.builder(equippable.slot())
                .model(RegistryKey.of(EquipmentAssetKeys.REGISTRY_KEY, asset)).build());
        return copy;
    }

    /** A stick with the model for the menu: a stick is never replaced by the chosen look. */
    public static ItemStack preview(Cosmetics.Category c, int item) {
        ItemStack stack = new ItemStack(Items.STICK);
        stack.set(DataComponentTypes.ITEM_MODEL, model(c, item, c == Cosmetics.Category.SWORD ? "sword" : "chestplate"));
        return stack;
    }
}
