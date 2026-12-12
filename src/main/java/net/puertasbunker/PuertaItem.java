package net.puertasbunker;

import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

public class PuertaItem extends BlockItem {
    public PuertaItem(Block block, Settings settings) { super(block, settings); }

    @Override
    public Text getName(ItemStack stack) {
        int[] t = PuertaBloque.tamanoDe(stack);
        return Text.translatable("item.puertasbunker.puerta_bunker.tam", t[0], t[1]);
    }
}
