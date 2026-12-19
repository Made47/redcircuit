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
import pl.geesio.redcircuit.platform.common.crafting.SizedIngredient;
import pl.geesio.redcircuit.platform.items.IItemHandlerModifiable;

import java.util.List;

/**
 * Receptura pieca do stopów: kilka składników z ilościami (w dowolnych slotach) -> wynik.
 * JSON:
 * <pre>{
 *   "type": "redcircuit:alloying",
 *   "ingredients": [{"item": "minecraft:copper_ingot"}, {"item": "minecraft:redstone", "count": 4}],
 *   "result": {"id": "redcircuit:signal_alloy_ingot"},
 *   "cooktime": 200
 * }</pre>
 */
public record AlloyRecipe(ResourceLocation id, List<SizedIngredient> inputs, ItemStack result, int cookTime) implements Recipe<AlloyRecipe.Input> {

    /** Wejście receptury: zawartość 9 slotów pieca. */
    public static class Input extends net.minecraft.world.SimpleContainer {
        private final List<ItemStack> items;

        public Input(List<ItemStack> items) {
            super(items.toArray(new ItemStack[0]));
            this.items = items;
        }

        public List<ItemStack> items() {
            return items;
        }
    }

    /** Przydział: ile sztuk z którego slotu zużyć (null, jeśli składników brakuje). */
    public int[] allocate(List<ItemStack> items) {
        int[] avail = new int[items.size()];
        int[] take = new int[items.size()];
        for (int i = 0; i < items.size(); i++) avail[i] = items.get(i).getCount();
        for (SizedIngredient ing : inputs) {
            int need = ing.count();
            for (int i = 0; i < items.size() && need > 0; i++) {
                if (avail[i] <= 0 || !ing.ingredient().test(items.get(i))) continue;
                int t = Math.min(need, avail[i]);
                avail[i] -= t;
                take[i] += t;
                need -= t;
            }
            if (need > 0) return null;
        }
        return take;
    }

    /** Zużywa składniki ze slotów 0..8 podanego magazynu. */
    public void consume(IItemHandlerModifiable handler, int firstSlot, int slots) {
        List<ItemStack> items = new java.util.ArrayList<>();
        for (int i = 0; i < slots; i++) items.add(handler.getStackInSlot(firstSlot + i));
        int[] take = allocate(items);
        if (take == null) return;
        for (int i = 0; i < slots; i++) {
            if (take[i] <= 0) continue;
            ItemStack s = handler.getStackInSlot(firstSlot + i).copy();
            ItemStack remainder = !s.getRecipeRemainder().isEmpty() ? s.getRecipeRemainder() : ItemStack.EMPTY;
            s.shrink(take[i]);
            handler.setStackInSlot(firstSlot + i, s.isEmpty() ? remainder : s);
        }
    }

    @Override
    public boolean matches(Input input, Level level) {
        return allocate(input.items()) != null;
    }

    @Override
    public ItemStack assemble(Input input, RegistryAccess registries) {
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
        NonNullList<Ingredient> list = NonNullList.create();
        for (SizedIngredient s : inputs) list.add(s.ingredient());
        return list;
    }

    /** Nie pokazuj w książce receptur (osobne urządzenie). */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.ALLOYING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.ALLOYING.get();
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    public static class Serializer implements RecipeSerializer<AlloyRecipe> {
        @Override
        public AlloyRecipe fromJson(ResourceLocation id, JsonObject json) {
            List<SizedIngredient> inputs = new java.util.ArrayList<>();
            for (var e : GsonHelper.getAsJsonArray(json, "ingredients")) inputs.add(SizedIngredient.fromJson(e));
            ItemStack result = Recipes.stackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            return new AlloyRecipe(id, inputs, result, GsonHelper.getAsInt(json, "cooktime", 200));
        }

        @Override
        public AlloyRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            List<SizedIngredient> inputs = buf.readList(SizedIngredient::fromNetwork);
            return new AlloyRecipe(id, inputs, buf.readItem(), buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, AlloyRecipe r) {
            buf.writeCollection(r.inputs(), (b, i) -> i.toNetwork(b));
            buf.writeItem(r.result());
            buf.writeVarInt(r.cookTime());
        }
    }
}
