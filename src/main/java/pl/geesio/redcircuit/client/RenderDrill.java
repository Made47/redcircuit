package pl.geesio.redcircuit.client;

import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;

/**
 * Wiertarka w dłoni. Zwykłe narzędzia mają ikonę po skosie, a wiertarka poziomo - bez tego
 * wiertło celowałoby w gracza. Ekwipunek i przedmiot na ziemi rysują się normalnie.
 */
public class RenderDrill implements IItemRenderer {
    @Override
    public boolean handleRenderType(ItemStack stack, ItemRenderType type) {
        return type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack stack, ItemRendererHelper helper) {
        return false;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        IIcon icon = stack.getItem().getIcon(stack, 0);
        if (icon == null) return;
        GL11.glPushMatrix();
        // Punkt trzymania zwykłego narzędzia -> obrót -> uchwyt wiertarki w tym punkcie.
        GL11.glTranslatef(0.81F, 0.19F, 0.0F);
        GL11.glRotatef(type == ItemRenderType.EQUIPPED ? 135.0F : 30.0F, 0.0F, 0.0F, 1.0F);
        GL11.glScalef(0.85F, 0.85F, 1.0F);
        GL11.glTranslatef(-0.23F, -0.25F, 0.0F);
        ItemRenderer.renderItemIn2D(Tessellator.instance, icon.getMinU(), icon.getMinV(), icon.getMaxU(), icon.getMaxV(),
                icon.getIconWidth(), icon.getIconHeight(), 0.0625F);
        GL11.glPopMatrix();
    }
}
