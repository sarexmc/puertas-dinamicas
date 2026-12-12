package net.puertasbunker;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;

public class PuertasBunkerCliente implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRendererFactories.register(PuertasBunker.TIPO_BE, PuertaRenderer::new);
    }
}
