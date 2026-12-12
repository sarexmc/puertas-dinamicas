package net.puertasbunker;

import net.minecraft.block.BlockState;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;

/**
 * Dibuja las dos hojas de la puerta girando 90° hacia atrás (misma animación que el original).
 * Marco local: x a la derecha (0..ancho), y arriba, z=1 cara frontal, z=0 cara trasera.
 */
public class PuertaRenderer implements BlockEntityRenderer<PuertaBE> {
    private static final Identifier TEX_IZQ = PuertasBunker.id("textures/block/hoja_izq.png");
    private static final Identifier TEX_DER = PuertasBunker.id("textures/block/hoja_der.png");
    private static final Identifier TEX_BORDE = PuertasBunker.id("textures/block/borde.png");
    private static final Identifier TEX_MANIJA = PuertasBunker.id("textures/block/manija.png");

    public PuertaRenderer(BlockEntityRendererFactory.Context ctx) {}

    public boolean rendersOutsideBoundingBox(PuertaBE be) { return true; }
    public int getRenderDistance() { return 192; }

    @Override
    public void render(PuertaBE be, float tickDelta, MatrixStack m, VertexConsumerProvider buf, int light, int overlay) {
        World world = be.getWorld();
        BlockState state = be.getCachedState();
        if (world == null || !(state.getBlock() instanceof PuertaBloque)) return;
        Direction f = state.get(PuertaBloque.FACING);
        Direction der = PuertaBloque.derecha(f);
        BlockPos o = be.getPos();
        int ancho = Math.max(1, be.ancho), alto = Math.max(1, be.alto);

        float p = MathHelper.lerp(tickDelta, be.anterior, be.progreso);
        float ease = p * p * (3f - 2f * p);
        float ang = 90f * ease;

        int colL = Math.min(1, ancho - 1), colR = Math.max(0, ancho - 2);
        int[] fL = new int[alto], bL = new int[alto], fR = new int[alto], bR = new int[alto];
        for (int j = 0; j < alto; j++) {
            BlockPos cl = o.offset(der, colL).up(j), cr = o.offset(der, colR).up(j);
            fL[j] = WorldRenderer.getLightmapCoordinates(world, cl.offset(f));
            bL[j] = WorldRenderer.getLightmapCoordinates(world, cl.offset(f.getOpposite()));
            fR[j] = WorldRenderer.getLightmapCoordinates(world, cr.offset(f));
            bR[j] = WorldRenderer.getLightmapCoordinates(world, cr.offset(f.getOpposite()));
        }

        float wL = ancho / 2f;
        m.push();
        m.translate(0.5, 0, 0.5);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-f.asRotation()));
        m.translate(-0.5, 0, -0.5);

        // hoja izquierda: bisagra en x=0.5
        m.push();
        m.translate(0.5, 0, 0.5);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ang));
        m.translate(-0.5, 0, -0.5);
        hoja(buf, m.peek(), true, 0f, wL, alto, fL, bL, overlay);
        m.pop();

        // hoja derecha: bisagra en x=ancho-0.5
        m.push();
        m.translate(ancho - 0.5, 0, 0.5);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-ang));
        m.translate(-(ancho - 0.5), 0, -0.5);
        hoja(buf, m.peek(), false, wL, ancho, alto, fR, bR, overlay);
        m.pop();

        m.pop();
    }

    private void hoja(VertexConsumerProvider buf, MatrixStack.Entry e, boolean izq, float xa, float xb,
                      int alto, int[] lf, int[] lb, int ov) {
        float wL = xb - xa;
        float libre = izq ? xb : xa;
        float bisagra = izq ? xa : xb;
        boolean estirar = PuertasBunker.CONFIG.estirarTextura;
        float kx = 1f / (estirar ? wL : Math.max(4f, wL));
        float kv = 1f / (estirar ? alto : Math.max(11f, alto));
        float span = alto * kv;
        float vTop = MathHelper.clamp(0.53f - span / 2f, 0f, 1f - span);

        float da = Math.abs(xa - libre) * kx, db = Math.abs(xb - libre) * kx;
        float ufa = izq ? 1f - da : da, ufb = izq ? 1f - db : db;
        float uba = izq ? da : 1f - da, ubb = izq ? db : 1f - db;

        // IMPORTANTE: pedir cada buffer justo antes de escribir en él (pedir otro cierra el anterior).
        // ---- cara frontal (z=1) ----
        VertexConsumer vf = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(izq ? TEX_IZQ : TEX_DER));
        for (int j = 0; j < alto; j++) {
            float v0 = vTop + span - j * kv, v1 = vTop + span - (j + 1) * kv;
            quad(vf, e, lf[j], ov, 0, 0, 1,
                    new float[]{xa, j, 1, xb, j, 1, xb, j + 1, 1, xa, j + 1, 1},
                    new float[]{ufa, v0, ufb, v0, ufb, v1, ufa, v1});
        }
        // ---- cara trasera (z=0) ----
        VertexConsumer vb = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(izq ? TEX_DER : TEX_IZQ));
        for (int j = 0; j < alto; j++) {
            float v0 = vTop + span - j * kv, v1 = vTop + span - (j + 1) * kv;
            quad(vb, e, lb[j], ov, 0, 0, -1,
                    new float[]{xa, j, 0, xb, j, 0, xb, j + 1, 0, xa, j + 1, 0},
                    new float[]{uba, v0, ubb, v0, ubb, v1, uba, v1});
        }

        // ---- cantos y tapas ----
        VertexConsumer vc = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(TEX_BORDE));
        float[] t = {0.1f, 0.1f, 0.4f, 0.1f, 0.4f, 0.4f, 0.1f, 0.4f};
        float nxL = izq ? 1f : -1f;
        for (int j = 0; j < alto; j++) {
            int l = Math.max(lf[j], lb[j]);
            quad(vc, e, l, ov, nxL, 0, 0, new float[]{libre, j, 0, libre, j, 1, libre, j + 1, 1, libre, j + 1, 0}, t);
            quad(vc, e, l, ov, -nxL, 0, 0, new float[]{bisagra, j, 0, bisagra, j, 1, bisagra, j + 1, 1, bisagra, j + 1, 0}, t);
        }
        quad(vc, e, lf[alto - 1], ov, 0, 1, 0, new float[]{xa, alto, 0, xb, alto, 0, xb, alto, 1, xa, alto, 1}, t);
        quad(vc, e, lf[0], ov, 0, -1, 0, new float[]{xa, 0, 0, xb, 0, 0, xb, 0, 1, xa, 0, 1}, t);

        // ---- manijas ----
        VertexConsumer vm = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(TEX_MANIJA));
        float hx = Math.min(1.9f, wL * 0.5f);
        float cx = izq ? libre - hx : libre + hx;
        float cy = Math.min(1.75f, alto * 0.4f);
        int fila = Math.min(alto - 1, (int) cy);
        caja(vm, e, cx - 0.1f, cy - 0.35f, 1f, cx + 0.1f, cy + 0.35f, 1.15f, lf[fila], ov);
        caja(vm, e, cx - 0.1f, cy - 0.35f, -0.15f, cx + 0.1f, cy + 0.35f, 0f, lb[fila], ov);
    }

    private static void caja(VertexConsumer vc, MatrixStack.Entry e, float x0, float y0, float z0,
                             float x1, float y1, float z1, int light, int ov) {
        float[] t = {0, 0, 1, 0, 1, 1, 0, 1};
        quad(vc, e, light, ov, 0, 0, 1, new float[]{x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1}, t);
        quad(vc, e, light, ov, 0, 0, -1, new float[]{x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0}, t);
        quad(vc, e, light, ov, 1, 0, 0, new float[]{x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0}, t);
        quad(vc, e, light, ov, -1, 0, 0, new float[]{x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0}, t);
        quad(vc, e, light, ov, 0, 1, 0, new float[]{x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1}, t);
        quad(vc, e, light, ov, 0, -1, 0, new float[]{x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1}, t);
    }

    private static void quad(VertexConsumer vc, MatrixStack.Entry e, int light, int ov,
                             float nx, float ny, float nz, float[] p, float[] uv) {
        for (int i = 0; i < 4; i++) {
            vc.vertex(e.getPositionMatrix(), p[i * 3], p[i * 3 + 1], p[i * 3 + 2])
              .color(255, 255, 255, 255).texture(uv[i * 2], uv[i * 2 + 1])
              .overlay(ov).light(light).normal(e, nx, ny, nz);
        }
    }
}
