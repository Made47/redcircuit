package pl.geesio.redcircuit.platform.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.Optional;

public final class Recipes {
    private Recipes() {}

    /** Odpowiednik getRecipeFor z 1.21 (zwraca recepturę z identyfikatorem). */
    public static <C extends Container, T extends Recipe<C>> Optional<RecipeHolder<T>> find(Level level, RecipeType<T> type, C input) {
        return level.getRecipeManager().getRecipeFor(type, input, level).map(r -> new RecipeHolder<>(r.getId(), r));
    }

    /** Wynik receptury w formacie 1.21 ({"id": ..., "count": n}) lub starszym ({"item": ...}). */
    public static ItemStack stackFromJson(JsonObject json) {
        String id = json.has("id") ? GsonHelper.getAsString(json, "id") : GsonHelper.getAsString(json, "item");
        Item item = BuiltInRegistries.ITEM.getOptional(new ResourceLocation(id))
                .orElseThrow(() -> new JsonParseException("Nieznany przedmiot: " + id));
        if (item == Items.AIR) return ItemStack.EMPTY;
        return new ItemStack(item, GsonHelper.getAsInt(json, "count", 1));
    }
}
