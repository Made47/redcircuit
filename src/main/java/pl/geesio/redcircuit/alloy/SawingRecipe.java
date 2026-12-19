package pl.geesio.redcircuit.alloy;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import pl.geesio.redcircuit.platform.recipe.Recipes;
import pl.geesio.redcircuit.platform.recipe.SingleRecipeInput;
import pl.geesio.redcircuit.platform.common.crafting.SizedIngredient;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * Receptura tartaku: jeden przedmiot -> wynik (+ opcjonalny produkt uboczny z szansą).
 * JSON:
 * <pre>{
 *   "type": "redcircuit:sawing",
 *   "ingredient": {"tag": "minecraft:oak_logs"},
 *   "result": {"id": "minecraft:oak_planks", "count": 6},
 *   "bonus": {"id": "redcircuit:sawdust"}, "bonus_chance": 1.0,
 *   "time": 100
 * }</pre>
 */
public record SawingRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, ItemStack bonus, float bonusChance, int time)
        implements Recipe<SingleRecipeInput> {

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, RegistryAccess registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, ingredient);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.SAWING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.SAWING.get();
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    public static class Serializer implements RecipeSerializer<SawingRecipe> {
        @Override
        public SawingRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient ingredient = Ingredient.fromJson(json.get("ingredient"), false);
            ItemStack result = Recipes.stackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            ItemStack bonus = json.has("bonus") ? Recipes.stackFromJson(GsonHelper.getAsJsonObject(json, "bonus")) : ItemStack.EMPTY;
            float chance = GsonHelper.getAsFloat(json, "bonus_chance", 0f);
            int time = GsonHelper.getAsInt(json, "time", 200);
            return new SawingRecipe(id, ingredient, result, bonus, chance, time);
        }

        @Override
        public SawingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new SawingRecipe(id, Ingredient.fromNetwork(buf), buf.readItem(), buf.readItem(), buf.readFloat(), buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, SawingRecipe r) {
            r.ingredient().toNetwork(buf);
            buf.writeItem(r.result());
            buf.writeItem(r.bonus());
            buf.writeFloat(r.bonusChance());
            buf.writeVarInt(r.time());
        }
    }
}
