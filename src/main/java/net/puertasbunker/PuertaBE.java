package net.puertasbunker;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Vive en la celda origen. Guarda el tamaño (sincronizado al cliente) y la animación. */
public class PuertaBE extends BlockEntity {
    public static final int DURACION = 60; // ticks (3 s), igual que el original
    public int ancho = 8, alto = 11;
    public boolean alimentada;
    // animación (solo cliente)
    public float progreso, anterior;
    public boolean iniciada;

    public PuertaBE(BlockPos pos, BlockState state) { super(PuertasBunker.TIPO_BE, pos, state); }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.writeNbt(nbt, lookup);
        nbt.putInt("ancho", ancho);
        nbt.putInt("alto", alto);
        nbt.putBoolean("alimentada", alimentada);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.readNbt(nbt, lookup);
        if (nbt.contains("ancho")) ancho = Math.max(1, nbt.getInt("ancho"));
        if (nbt.contains("alto")) alto = Math.max(1, nbt.getInt("alto"));
        alimentada = nbt.getBoolean("alimentada");
    }

    @Override public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup lookup) { return createNbt(lookup); }
    @Override public Packet<ClientPlayPacketListener> toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }

    public static void tickCliente(World world, BlockPos pos, BlockState state, PuertaBE be) {
        if (!(state.getBlock() instanceof PuertaBloque)) return;
        float meta = state.get(PuertaBloque.OPEN) ? 1f : 0f;
        if (!be.iniciada) { be.progreso = meta; be.anterior = meta; be.iniciada = true; return; }
        be.anterior = be.progreso;
        float paso = 1f / DURACION;
        if (be.progreso < meta) be.progreso = Math.min(meta, be.progreso + paso);
        else if (be.progreso > meta) be.progreso = Math.max(meta, be.progreso - paso);
    }
}
