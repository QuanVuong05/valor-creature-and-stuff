package com.valorcns.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * A flat picture (an indicator, a ground effect) cut into cells that each lie on the ground under them, with walls
 * closing the gaps at the steps, so the picture follows uneven ground and stays in one piece.
 * A cell with no ground in reach is put at the height of the spot where the picture is centred or at the lowest step,
 * whichever is lower (never up on the highest step).
 */
public final class TerrainGrid {
    public static final double CELL = 0.75D;
    private static final int MAX_CELLS = 48;

    /** Receives one quad: four corners (camera relative), u/v in 0..1 over the whole picture. */
    public interface Emitter {
        void quad(double[] x, double[] y, double[] z, float[] u, float[] v, boolean wall);
    }

    private final int nu;
    private final int nv;
    private final double[][] ground; // absolute height of the ground of each cell
    private final double wx;
    private final double wz;
    private final double rx;
    private final double rz;
    private final double fx;
    private final double fz;
    private final double halfU;
    private final double vTop;
    private final double dv;
    private final double du;

    private TerrainGrid(int nu, int nv, double[][] ground, double wx, double wz, double rx, double rz, double fx, double fz,
                        double halfU, double vTop, double du, double dv) {
        this.nu = nu;
        this.nv = nv;
        this.ground = ground;
        this.wx = wx;
        this.wz = wz;
        this.rx = rx;
        this.rz = rz;
        this.fx = fx;
        this.fz = fz;
        this.halfU = halfU;
        this.vTop = vTop;
        this.du = du;
        this.dv = dv;
    }

    /** (wx, wy, wz) is the centre of the picture in the world, wy near the ground; u goes along r, v (from vTop to vBottom) along f. */
    public static TerrainGrid build(Level level, double wx, double wy, double wz, double rx, double rz, double fx, double fz,
                                    double halfU, double vTop, double vBottom, double stepUp, double stepDown) {
        int nu = Mth.clamp((int) Math.ceil(2.0D * halfU / CELL), 1, MAX_CELLS);
        int nv = Mth.clamp((int) Math.ceil(Math.abs(vTop - vBottom) / CELL), 1, MAX_CELLS);
        double du = 2.0D * halfU / nu;
        double dv = (vBottom - vTop) / nv;
        double[][] ground = new double[nu][nv];
        double centre = level == null ? Double.NaN : surfaceY(level, wx, wz, wy, stepUp, stepDown);
        if (Double.isNaN(centre)) centre = wy;
        double lowest = Double.POSITIVE_INFINITY;
        for (int i = 0; i < nu; i++) {
            double mu = -halfU + (i + 0.5D) * du;
            for (int j = 0; j < nv; j++) {
                double mv = vTop + (j + 0.5D) * dv;
                double y = level == null ? centre
                        : surfaceY(level, wx + rx * mu + fx * mv, wz + rz * mu + fz * mv, wy, stepUp, stepDown);
                ground[i][j] = y;
                if (!Double.isNaN(y)) lowest = Math.min(lowest, y);
            }
        }
        double fill = Math.min(centre, lowest);
        for (int i = 0; i < nu; i++) {
            for (int j = 0; j < nv; j++) {
                if (Double.isNaN(ground[i][j])) ground[i][j] = fill;
            }
        }
        return new TerrainGrid(nu, nv, ground, wx, wz, rx, rz, fx, fz, halfU, vTop, du, dv);
    }

    /** The ground of the cell that holds the world position (x, z): the same heights the picture itself is drawn at. */
    public double groundAt(double x, double z) {
        double dx = x - this.wx;
        double dz = z - this.wz;
        double lu = dx * this.rx + dz * this.rz;
        double lv = dx * this.fx + dz * this.fz;
        int i = Mth.clamp((int) Math.floor((lu + this.halfU) / this.du), 0, this.nu - 1);
        int j = Mth.clamp((int) Math.floor((lv - this.vTop) / this.dv), 0, this.nv - 1);
        return this.ground[i][j];
    }

    /** The ground at the centre of the picture. */
    public double centreGround() {
        return ground[nu / 2][nv / 2];
    }

    /** Sends every quad to the emitter; yOffset is added to the heights (a little over the ground), cam is the camera position. */
    public void emit(Emitter emitter, double camX, double camY, double camZ, double yOffset) {
        this.emit(emitter, camX, camY, camZ, yOffset, false);
    }

    /**
     * Same, and drape = true: no walls; instead every cell is a slope whose corners take the height of the highest of the
     * cells that touch them, so the picture goes up and down the steps in one piece (the texture is not stretched from a
     * single edge, which makes streaks on thin lines such as cracks).
     */
    public void emit(Emitter emitter, double camX, double camY, double camZ, double yOffset, boolean drape) {
        double[] x = new double[4];
        double[] y = new double[4];
        double[] z = new double[4];
        float[] u = new float[4];
        float[] v = new float[4];
        for (int i = 0; i < nu; i++) {
            double u0 = -halfU + i * du;
            double u1 = u0 + du;
            float tu0 = (float) i / nu;
            float tu1 = (float) (i + 1) / nu;
            for (int j = 0; j < nv; j++) {
                double v0 = vTop + j * dv;
                double v1 = v0 + dv;
                float tv0 = (float) j / nv;
                float tv1 = (float) (j + 1) / nv;
                double h = ground[i][j] + yOffset - camY;
                double h0 = h;
                double h1 = h;
                double h2 = h;
                double h3 = h;
                if (drape) { // corners: (i, j), (i+1, j), (i+1, j+1), (i, j+1)
                    h0 = corner(i, j) + yOffset - camY;
                    h1 = corner(i + 1, j) + yOffset - camY;
                    h2 = corner(i + 1, j + 1) + yOffset - camY;
                    h3 = corner(i, j + 1) + yOffset - camY;
                }
                set(x, y, z, u, v, 0, u0, v0, h0, tu0, tv0, camX, camZ);
                set(x, y, z, u, v, 1, u1, v0, h1, tu1, tv0, camX, camZ);
                set(x, y, z, u, v, 2, u1, v1, h2, tu1, tv1, camX, camZ);
                set(x, y, z, u, v, 3, u0, v1, h3, tu0, tv1, camX, camZ);
                emitter.quad(x, y, z, u, v, false);
            }
        }
        if (drape) return;
        // The side of every step: a wall between two neighbours of different heights
        for (int i = 0; i < nu; i++) {
            double u0 = -halfU + i * du;
            double u1 = u0 + du;
            for (int j = 0; j < nv; j++) {
                double v0 = vTop + j * dv;
                double v1 = v0 + dv;
                float tv0 = (float) j / nv;
                float tv1 = (float) (j + 1) / nv;
                if (i + 1 < nu && Math.abs(ground[i][j] - ground[i + 1][j]) > 1.0E-4D) {
                    float tu = (float) (i + 1) / nu;
                    double ya = ground[i][j] + yOffset - camY;
                    double yb = ground[i + 1][j] + yOffset - camY;
                    // The picture goes on down the wall at its real size (from the high edge towards the low side) instead
                    // of the edge being stretched up, which made streaks
                    float shift = (float) (Math.abs(ya - yb) / (2.0D * halfU));
                    float tua = ya >= yb ? tu : Mth.clamp(tu - shift, 0.0F, 1.0F);
                    float tub = ya >= yb ? Mth.clamp(tu + shift, 0.0F, 1.0F) : tu;
                    set(x, y, z, u, v, 0, u1, v0, ya, tua, tv0, camX, camZ);
                    set(x, y, z, u, v, 1, u1, v1, ya, tua, tv1, camX, camZ);
                    set(x, y, z, u, v, 2, u1, v1, yb, tub, tv1, camX, camZ);
                    set(x, y, z, u, v, 3, u1, v0, yb, tub, tv0, camX, camZ);
                    emitter.quad(x, y, z, u, v, true);
                }
                if (j + 1 < nv && Math.abs(ground[i][j] - ground[i][j + 1]) > 1.0E-4D) {
                    float tu0 = (float) i / nu;
                    float tu1 = (float) (i + 1) / nu;
                    float tv = (float) (j + 1) / nv;
                    double ya = ground[i][j] + yOffset - camY;
                    double yb = ground[i][j + 1] + yOffset - camY;
                    float shift = (float) (Math.abs(ya - yb) / Math.abs(dv * nv));
                    float tva = ya >= yb ? tv : Mth.clamp(tv - shift, 0.0F, 1.0F);
                    float tvb = ya >= yb ? Mth.clamp(tv + shift, 0.0F, 1.0F) : tv;
                    set(x, y, z, u, v, 0, u0, v1, ya, tu0, tva, camX, camZ);
                    set(x, y, z, u, v, 1, u1, v1, ya, tu1, tva, camX, camZ);
                    set(x, y, z, u, v, 2, u1, v1, yb, tu1, tvb, camX, camZ);
                    set(x, y, z, u, v, 3, u0, v1, yb, tu0, tvb, camX, camZ);
                    emitter.quad(x, y, z, u, v, true);
                }
            }
        }
    }

    /** The highest ground of the (up to four) cells around the corner (ci, cj) of the grid. */
    private double corner(int ci, int cj) {
        double best = Double.NEGATIVE_INFINITY;
        for (int a = ci - 1; a <= ci; a++) {
            for (int b = cj - 1; b <= cj; b++) {
                if (a >= 0 && b >= 0 && a < this.nu && b < this.nv) best = Math.max(best, this.ground[a][b]);
            }
        }
        return best;
    }

    private void set(double[] x, double[] y, double[] z, float[] u, float[] v, int k, double lu, double lv, double h,
                     float tu, float tv, double camX, double camZ) {
        x[k] = wx + rx * lu + fx * lv - camX;
        z[k] = wz + rz * lu + fz * lv - camZ;
        y[k] = h;
        u[k] = tu;
        v[k] = tv;
    }

    /**
     * The top of the ground under (x, z) nearest to the height refY, at most stepUp over it and stepDown under it: a block
     * with room over it. NaN if there is none.
     */
    public static double surfaceY(Level level, double x, double z, double refY, double stepUp, double stepDown) {
        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        int base = Mth.floor(refY);
        int up = (int) Math.ceil(stepUp);
        int down = (int) Math.ceil(stepDown);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        // outwards from the height of the feet: the nearest floor wins (a roof over the head does not)
        for (int d = 0; d <= Math.max(up, down); d++) {
            for (int sign = 0; sign < 2; sign++) {
                int by = sign == 0 ? base + d : base - d;
                if (sign == 1 && d == 0) continue;
                if (sign == 0 && d > up) continue;
                if (sign == 1 && d > down) continue;
                pos.set(bx, by, bz);
                var state = level.getBlockState(pos);
                var shape = state.getCollisionShape(level, pos);
                double top;
                if (state.getBlock() instanceof net.minecraft.world.level.block.SnowLayerBlock) {
                    // a layer of snow is as high as its layers, even where its collision is smaller (or none)
                    top = by + state.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) / 8.0D;
                } else if (!shape.isEmpty()) {
                    top = by + shape.max(Direction.Axis.Y);
                } else if (!state.getFluidState().isEmpty()) {
                    top = by + state.getFluidState().getHeight(level, pos); // the surface of water / lava is a floor too
                } else {
                    continue;
                }
                if (top > refY + stepUp || top < refY - stepDown) continue;
                pos.set(bx, by + 1, bz);
                var above = level.getBlockState(pos);
                if (above.getBlock() instanceof net.minecraft.world.level.block.SnowLayerBlock) {
                    // snow lying on the block: the floor is the top of the snow
                    return Math.max(top, by + 1 + above.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) / 8.0D);
                }
                if (!above.getCollisionShape(level, pos).isEmpty() || !above.getFluidState().isEmpty()) continue; // covered: not a floor
                return top;
            }
        }
        return Double.NaN;
    }
}
