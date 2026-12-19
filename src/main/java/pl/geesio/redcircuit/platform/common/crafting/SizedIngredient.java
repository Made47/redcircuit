package pl.geesio.redcircuit.platform.common.crafting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.crafting.Ingredient;

/** Składnik z ilością (zamiennik SizedIngredient z NeoForge 1.21). JSON: {"item"/"tag": ..., "count": n}. */
public record SizedIngredient(Ingredient ingredient, int count) {
    public static SizedIngredient fromJson(JsonElement json) {
        int count = json.isJsonObject() ? GsonHelper.getAsInt(json.getAsJsonObject(), "count", 1) : 1;
        JsonElement ing = json;
        if (json.isJsonObject() && json.getAsJsonObject().has("count")) {
            JsonObject copy = json.getAsJsonObject().deepCopy();
            copy.remove("count");
            ing = copy;
        }
        return new SizedIngredient(Ingredient.fromJson(ing, false), count);
    }

    /** Wszystkie pasujące przedmioty z ilością (do JEI). */
    public net.minecraft.world.item.ItemStack[] getItems() {
        net.minecraft.world.item.ItemStack[] items = ingredient.getItems();
        net.minecraft.world.item.ItemStack[] out = new net.minecraft.world.item.ItemStack[items.length];
        for (int i = 0; i < items.length; i++) out[i] = items[i].copyWithCount(count);
        return out;
    }

    public void toNetwork(FriendlyByteBuf buf) {
        ingredient.toNetwork(buf);
        buf.writeVarInt(count);
    }

    public static SizedIngredient fromNetwork(FriendlyByteBuf buf) {
        return new SizedIngredient(Ingredient.fromNetwork(buf), buf.readVarInt());
    }
}
