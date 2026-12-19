package pl.geesio.redcircuit.registry;

import pl.geesio.redcircuit.platform.component.NbtComponent;
import pl.geesio.redcircuit.platform.component.SimpleFluidContent;

/** Dane przedmiotów - w 1.20.1 trzymane w NBT przedmiotu (w 1.21 są to komponenty danych). */
public final class ModDataComponents {
    private ModDataComponents() {}

    /** Energia (FE) zgromadzona w przedmiocie, np. w baterii. */
    public static final NbtComponent<Integer> ENERGY = NbtComponent.ofInt("Energy");

    /** Zawartość zbiornika na ciecz (zachowywana po rozbiciu bloku). */
    public static final NbtComponent<SimpleFluidContent> FLUID = new NbtComponent<>("Fluid",
            (tag, key) -> SimpleFluidContent.load(tag.getCompound(key)),
            (tag, key, value) -> tag.put(key, value.save()));

    /** Tryb wiertarki: true = kopanie 3x3. */
    public static final NbtComponent<Boolean> DRILL_AREA = NbtComponent.ofBool("DrillArea");

    /** Częstotliwość pilota bezprzewodowego. */
    public static final NbtComponent<Integer> FREQUENCY = NbtComponent.ofInt("Frequency");
}
