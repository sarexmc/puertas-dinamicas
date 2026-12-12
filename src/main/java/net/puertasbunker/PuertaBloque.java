package net.puertasbunker;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;

/**
 * Puerta multibloque de tamaño variable (ancho x alto). Cada celda guarda su posición (dx, dy).
 * Marco local: x = hacia la derecha de quien mira el frente, y = arriba, frente = FACING.
 */
public class PuertaBloque extends BlockWithEntity {
    public static final MapCodec<PuertaBloque> CODEC = createCodec(PuertaBloque::new);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = Properties.OPEN;
    public static final BooleanProperty LIBRE = BooleanProperty.of("libre");
    public static final IntProperty DX = IntProperty.of("dx", 0, 15);
    public static final IntProperty DY = IntProperty.of("dy", 0, 15);
    public static final int MAX = 16, MIN_ANCHO = 3, MIN_ALTO = 2;

    private static boolean ocupado = false;

    public PuertaBloque(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState()
                .with(FACING, Direction.NORTH).with(OPEN, false).with(LIBRE, false).with(DX, 0).with(DY, 0));
    }

    @Override protected MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> b) { b.add(FACING, OPEN, LIBRE, DX, DY); }
    @Override public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.INVISIBLE; }

    // ---------- geometría ----------
    public static Direction derecha(Direction f) { return f.rotateYCounterclockwise(); }
    public static BlockPos celda(BlockPos o, Direction f, int i, int j) { return o.offset(derecha(f), i).up(j); }
    public static BlockPos origen(BlockPos pos, BlockState s) {
        return pos.offset(derecha(s.get(FACING)).getOpposite(), s.get(DX)).down(s.get(DY));
    }
    public static boolean esDeEstaPuerta(BlockState s, Direction f, int i, int j) {
        return s.isOf(PuertasBunker.PUERTA) && s.get(FACING) == f && s.get(DX) == i && s.get(DY) == j;
    }
    /** Mide la puerta contando celdas consecutivas desde el origen. */
    public static int[] medir(World w, BlockPos o, Direction f) {
        int a = 0, h = 0;
        while (a < MAX && esDeEstaPuerta(w.getBlockState(celda(o, f, a, 0)), f, a, 0)) a++;
        while (h < MAX && esDeEstaPuerta(w.getBlockState(celda(o, f, 0, h)), f, 0, h)) h++;
        return new int[]{a, h};
    }

    // ---------- tamaño en el ítem ----------
    public static int[] tamanoDe(ItemStack stack) {
        int a = 8, h = 11;
        NbtComponent c = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (c != null) {
            NbtCompound n = c.copyNbt();
            if (n.contains("pb_ancho")) a = n.getInt("pb_ancho");
            if (n.contains("pb_alto")) h = n.getInt("pb_alto");
        }
        return new int[]{Math.max(MIN_ANCHO, Math.min(MAX, a)), Math.max(MIN_ALTO, Math.min(MAX, h))};
    }
    public static ItemStack crearItem(int a, int h) {
        ItemStack s = new ItemStack(PuertasBunker.ITEM);
        NbtCompound n = new NbtCompound();
        n.putInt("pb_ancho", Math.max(MIN_ANCHO, Math.min(MAX, a)));
        n.putInt("pb_alto", Math.max(MIN_ALTO, Math.min(MAX, h)));
        s.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(n));
        return s;
    }

    // ---------- colocación ----------
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        int[] t = tamanoDe(ctx.getStack());
        Direction f = ctx.getHorizontalPlayerFacing().getOpposite();
        World w = ctx.getWorld();
        BlockPos o = ctx.getBlockPos();
        for (int i = 0; i < t[0]; i++) for (int j = 0; j < t[1]; j++) {
            BlockPos p = celda(o, f, i, j);
            if (w.isOutOfHeightLimit(p)) return null;
            if (i == 0 && j == 0) continue;
            if (!w.getBlockState(p).isReplaceable()) return null;
        }
        return getDefaultState().with(FACING, f);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (world.isClient) return;
        int[] t = tamanoDe(stack);
        Direction f = state.get(FACING);
        boolean prev = ocupado; ocupado = true;
        try {
            for (int i = 0; i < t[0]; i++) for (int j = 0; j < t[1]; j++) {
                if (i == 0 && j == 0) continue;
                world.setBlockState(celda(pos, f, i, j),
                        getDefaultState().with(FACING, f).with(DX, i).with(DY, j), Block.NOTIFY_ALL);
            }
        } finally { ocupado = prev; }
        if (world.getBlockEntity(pos) instanceof PuertaBE be) {
            be.ancho = t[0]; be.alto = t[1];
            be.markDirty();
            world.updateListeners(pos, state, state, Block.NOTIFY_ALL);
            if (hayRedstone(world, pos, f, t[0], t[1])) { be.alimentada = true; cambiar(world, pos, f, true); }
        }
    }

    // ---------- forma ----------
    @Override
    public VoxelShape getOutlineShape(BlockState s, BlockView w, BlockPos p, net.minecraft.block.ShapeContext c) {
        return s.get(LIBRE) ? VoxelShapes.empty() : VoxelShapes.fullCube();
    }
    @Override
    public VoxelShape getCollisionShape(BlockState s, BlockView w, BlockPos p, net.minecraft.block.ShapeContext c) {
        return s.get(LIBRE) ? VoxelShapes.empty() : VoxelShapes.fullCube();
    }
    public int getOpacity(BlockState s, BlockView w, BlockPos p) { return s.get(LIBRE) ? 0 : 15; }
    public boolean isTransparent(BlockState s, BlockView w, BlockPos p) { return s.get(LIBRE); }

    // ---------- abrir / cerrar ----------
    public static void cambiar(World w, BlockPos o, Direction f, boolean abrir) {
        int[] t = medir(w, o, f);
        int ancho = t[0], alto = t[1];
        if (ancho < 1 || alto < 1) return;
        boolean prev = ocupado; ocupado = true;
        try {
            for (int i = 0; i < ancho; i++) for (int j = 0; j < alto; j++) {
                BlockPos p = celda(o, f, i, j);
                BlockState s = w.getBlockState(p);
                if (!esDeEstaPuerta(s, f, i, j)) continue;
                boolean libre = abrir && i >= 1 && i <= ancho - 2;
                if (s.get(OPEN) != abrir || s.get(LIBRE) != libre)
                    w.setBlockState(p, s.with(OPEN, abrir).with(LIBRE, libre), Block.NOTIFY_LISTENERS);
            }
            if (abrir) colocarHojas(w, o, f, ancho, alto); else quitarHojas(w, o, f, ancho, alto);
        } finally { ocupado = prev; }
        BlockPos c = celda(o, f, ancho / 2, alto / 2);
        w.playSound(null, c, abrir ? PuertasBunker.ABRIR : PuertasBunker.CERRAR, SoundCategory.BLOCKS, 3.0f, 1.0f);
        int seg = PuertasBunker.CONFIG.cierreAutomaticoSegundos;
        if (abrir && seg > 0) w.scheduleBlockTick(o, PuertasBunker.PUERTA, seg * 20 + PuertaBE.DURACION);
    }

    private static int largo(int ancho) { return (int) Math.ceil(ancho / 2.0) - 1; }

    /** Bloques invisibles donde quedan las hojas abiertas (detrás de las columnas de los extremos). */
    private static void colocarHojas(World w, BlockPos o, Direction f, int ancho, int alto) {
        Direction atras = f.getOpposite();
        for (int col : new int[]{0, ancho - 1}) for (int d = 1; d <= largo(ancho); d++) for (int j = 0; j < alto; j++) {
            BlockPos p = celda(o, f, col, j).offset(atras, d);
            if (w.isOutOfHeightLimit(p)) continue;
            BlockState s = w.getBlockState(p);
            if (s.isAir() || s.isReplaceable())
                w.setBlockState(p, PuertasBunker.HOJA.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
    }
    private static void quitarHojas(World w, BlockPos o, Direction f, int ancho, int alto) {
        Direction atras = f.getOpposite();
        for (int col : new int[]{0, ancho - 1}) for (int d = 1; d <= largo(ancho); d++) for (int j = 0; j < alto; j++) {
            BlockPos p = celda(o, f, col, j).offset(atras, d);
            if (w.getBlockState(p).isOf(PuertasBunker.HOJA))
                w.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
    }

    private static boolean hayRedstone(World w, BlockPos o, Direction f, int ancho, int alto) {
        for (int i = 0; i < ancho; i++) for (int j = 0; j < alto; j++)
            if (w.isReceivingRedstonePower(celda(o, f, i, j))) return true;
        return false;
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        Config c = PuertasBunker.CONFIG;
        if (!c.abrirConClic) return ActionResult.PASS;
        if (c.soloOperadores && !(player.isCreative() || player.hasPermissionLevel(2))) return ActionResult.FAIL;
        if (!world.isClient) {
            BlockPos o = origen(pos, state);
            Direction f = state.get(FACING);
            cambiar(world, o, f, !state.get(OPEN));
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    public void neighborUpdate(BlockState state, World world, BlockPos pos, Block source, BlockPos sourcePos, boolean notify) {
        if (world.isClient || ocupado) return;
        BlockPos o = origen(pos, state);
        if (!(world.getBlockEntity(o) instanceof PuertaBE be)) return;
        Direction f = state.get(FACING);
        boolean hay = hayRedstone(world, o, f, be.ancho, be.alto);
        if (hay != be.alimentada) { be.alimentada = hay; be.markDirty(); cambiar(world, o, f, hay); }
    }

    @Override
    public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(DX) == 0 && state.get(DY) == 0 && state.get(OPEN)) {
            if (world.getBlockEntity(pos) instanceof PuertaBE be && be.alimentada) return;
            cambiar(world, pos, state.get(FACING), false);
        }
    }

    // ---------- romper ----------
    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient && !player.isCreative() && !ocupado) {
            BlockPos o = origen(pos, state);
            int[] t = medir(world, o, state.get(FACING));
            if (world.getBlockEntity(o) instanceof PuertaBE be) t = new int[]{be.ancho, be.alto};
            Block.dropStack(world, pos, crearItem(t[0], t[1]));
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && !ocupado && !world.isClient) {
            ocupado = true;
            try {
                Direction f = state.get(FACING);
                BlockPos o = origen(pos, state);
                int ancho = 0, alto = 0;
                if (world.getBlockEntity(o) instanceof PuertaBE be) { ancho = be.ancho; alto = be.alto; }
                for (int i = 0; i < MAX; i++) for (int j = 0; j < MAX; j++) {
                    BlockPos p = celda(o, f, i, j);
                    if (p.equals(pos)) continue;
                    if (esDeEstaPuerta(world.getBlockState(p), f, i, j)) {
                        world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
                        ancho = Math.max(ancho, i + 1); alto = Math.max(alto, j + 1);
                    }
                }
                if (ancho > 0 && alto > 0) quitarHojas(world, o, f, ancho, alto);
            } finally { ocupado = false; }
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    public ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state) {
        if (world.getBlockEntity(origen(pos, state)) instanceof PuertaBE be) return crearItem(be.ancho, be.alto);
        return crearItem(8, 11);
    }

    // ---------- block entity ----------
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return (state.get(DX) == 0 && state.get(DY) == 0) ? new PuertaBE(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? validateTicker(type, PuertasBunker.TIPO_BE, PuertaBE::tickCliente) : null;
    }
}
