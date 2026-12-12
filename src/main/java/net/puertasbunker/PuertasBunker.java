package net.puertasbunker;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class PuertasBunker implements ModInitializer {
    public static final String ID = "puertasbunker";
    public static Config CONFIG;
    public static PuertaBloque PUERTA;
    public static HojaBloque HOJA;
    public static Item ITEM;
    public static BlockEntityType<PuertaBE> TIPO_BE;
    public static SoundEvent ABRIR, CERRAR;

    public static Identifier id(String p) { return Identifier.of(ID, p); }

    @Override
    public void onInitialize() {
        CONFIG = Config.cargar();

        ABRIR = Registry.register(Registries.SOUND_EVENT, id("puerta.abrir"), SoundEvent.of(id("puerta.abrir")));
        CERRAR = Registry.register(Registries.SOUND_EVENT, id("puerta.cerrar"), SoundEvent.of(id("puerta.cerrar")));

        PUERTA = Registry.register(Registries.BLOCK, id("puerta_bunker"), new PuertaBloque(
                AbstractBlock.Settings.create().mapColor(MapColor.GRAY).strength(5.0f, 1200.0f)
                        .sounds(BlockSoundGroup.NETHERITE).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)
                        .suffocates((s, w, p) -> false).blockVision((s, w, p) -> false)));
        HOJA = Registry.register(Registries.BLOCK, id("puerta_hoja"), new HojaBloque(
                AbstractBlock.Settings.create().mapColor(MapColor.GRAY).strength(1.0f, 1200.0f)
                        .sounds(BlockSoundGroup.NETHERITE).nonOpaque().dropsNothing()
                        .pistonBehavior(PistonBehavior.BLOCK)
                        .suffocates((s, w, p) -> false).blockVision((s, w, p) -> false)));

        ITEM = Registry.register(Registries.ITEM, id("puerta_bunker"), new PuertaItem(PUERTA, new Item.Settings()));
        TIPO_BE = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("puerta"),
                FabricBlockEntityTypeBuilder.create(PuertaBE::new, PUERTA).build());

        ItemGroup tab = FabricItemGroup.builder()
                .icon(() -> PuertaBloque.crearItem(8, 11))
                .displayName(Text.translatable("itemGroup.puertasbunker.tab"))
                .entries((ctx, entries) -> {
                    for (int[] t : CONFIG.presets) {
                        if (t != null && t.length >= 2) entries.add(PuertaBloque.crearItem(t[0], t[1]));
                    }
                }).build();
        Registry.register(Registries.ITEM_GROUP, id("tab"), tab);

        // /puertabunker <ancho> <alto>  -> te da una puerta de ese tamaño
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(CommandManager.literal("puertabunker")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("ancho", IntegerArgumentType.integer(PuertaBloque.MIN_ANCHO, PuertaBloque.MAX))
                    .then(CommandManager.argument("alto", IntegerArgumentType.integer(PuertaBloque.MIN_ALTO, PuertaBloque.MAX))
                        .executes(ctx -> {
                            int a = IntegerArgumentType.getInteger(ctx, "ancho");
                            int h = IntegerArgumentType.getInteger(ctx, "alto");
                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                            p.getInventory().offerOrDrop(PuertaBloque.crearItem(a, h));
                            ctx.getSource().sendFeedback(() -> Text.literal("Puerta de búnker " + a + "x" + h + " entregada."), false);
                            return 1;
                        })))));
    }
}
