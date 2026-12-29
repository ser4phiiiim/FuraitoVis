package dev.furaito;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;

/** Other looks for swords. Only the picture changes: the item itself stays what it was. */
public final class Swords {
    private static final String[] MODELS = {"katana", "crimson_katana", "sakura", "neon", "frost", "flame", "crystal",
            "scythe", "cleaver", "dagger",
            "abyss", "emerald", "lightning", "candy", "moon", "jade"};

    /** The stack that should be drawn instead of this one. */
    public static ItemStack look(ItemStack stack) {
        int chosen = Cosmetics.Category.SWORD.selected();
        if (chosen == 0 || stack.isEmpty() || !stack.isIn(ItemTags.SWORDS)) return stack;
        ItemStack copy = stack.copy();
        copy.set(DataComponentTypes.ITEM_MODEL, Identifier.of("furaito", MODELS[chosen - 1]));
        return copy;
    }

    private static final ItemStack[] PREVIEWS = new ItemStack[MODELS.length];

    /** A stick with the sword model for the menu: a stick is never replaced by the chosen sword. */
    public static ItemStack preview(int item) {
        if (PREVIEWS[item] == null) {
            PREVIEWS[item] = new ItemStack(Items.STICK);
            PREVIEWS[item].set(DataComponentTypes.ITEM_MODEL, Identifier.of("furaito", MODELS[item]));
        }
        return PREVIEWS[item];
    }
}
