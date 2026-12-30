import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.IntStream;

/** Draws what vox.py saved. java Trace.java scene.bin shots.txt; each line of shots: out.png w h spp fov fog x y z tx ty tz */
public class Trace {
	static int W, H, D;
	static int[][] tex;
	static short[] grid;
	static boolean[] full;
	static float[][] light, quads;
	static final List<float[]> lamps = new ArrayList<>();
	static final int Q = 22; // corner, down, right; uv there and its change along both; texture; tint; normal

	public static void main(String[] a) throws Exception {
		try (var in = new DataInputStream(new BufferedInputStream(new FileInputStream(a[0]), 1 << 20))) { read(in); }
		for (String s : Files.readAllLines(Path.of(a[1]))) if (!s.isBlank()) shot(s.trim().split("\\s+"));
	}

	static void read(DataInputStream in) throws IOException {
		W = in.readInt(); H = in.readInt(); D = in.readInt();
		tex = new int[in.readInt()][256];
		for (int[] t : tex) for (int i = 0; i < 256; i++) t[i] = in.readInt();
		int n = in.readInt();
		full = new boolean[n]; light = new float[n][3]; quads = new float[n][];
		for (int i = 0; i < n; i++) {
			full[i] = in.readBoolean();
			for (int k = 0; k < 3; k++) light[i][k] = in.readFloat();
			int c = in.readInt();
			float[] f = quads[i] = new float[c * Q];
			for (int o = 0; o < f.length; o += Q) {
				float[] p = new float[9], u = new float[6];
				for (int k = 0; k < 9; k++) p[k] = in.readFloat();
				for (int k = 0; k < 6; k++) u[k] = in.readFloat();
				for (int k = 0; k < 3; k++) { f[o + k] = p[k]; f[o + 3 + k] = p[3 + k] - p[k]; f[o + 6 + k] = p[6 + k] - p[k]; }
				f[o + 9] = u[0]; f[o + 10] = u[1]; f[o + 11] = u[2] - u[0]; f[o + 12] = u[3] - u[1]; f[o + 13] = u[4] - u[0]; f[o + 14] = u[5] - u[1];
				f[o + 15] = in.readInt();
				for (int k = 0; k < 3; k++) f[o + 16 + k] = in.readFloat();
				float nx = f[o + 4] * f[o + 8] - f[o + 5] * f[o + 7], ny = f[o + 5] * f[o + 6] - f[o + 3] * f[o + 8], nz = f[o + 3] * f[o + 7] - f[o + 4] * f[o + 6];
				float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
				if (l == 0) l = 1;
				f[o + 19] = nx / l; f[o + 20] = ny / l; f[o + 21] = nz / l;
			}
		}
		byte[] b = in.readNBytes(W * H * D * 2);
		grid = new short[W * H * D];
		for (int i = 0; i < grid.length; i++) grid[i] = (short) ((b[2 * i] << 8) | (b[2 * i + 1] & 255));
		for (int x = 0; x < W; x++) for (int y = 0; y < H; y++) for (int z = 0; z < D; z++) {
			float[] l = light[grid[(x * H + y) * D + z]];
			if (l[2] > 0) lamps.add(new float[]{x + .5f, y + .4f, z + .5f, l[0], l[1], l[2]});
		}
	}

	static final class Hit { float t, nx, ny, nz, r, g, b; boolean glow; }

	/** @return whether something was hit within max; h is filled unless it is null */
	static boolean ray(double ox, double oy, double oz, double dx, double dy, double dz, double max, Hit h, SplittableRandom rnd) {
		double t = 0, t1 = max;
		double[] o = {ox, oy, oz}, d = {dx, dy, dz};
		int[] s = {W, H, D};
		for (int k = 0; k < 3; k++) {
			if (Math.abs(d[k]) < 1e-12) { if (o[k] < 0 || o[k] >= s[k]) return false; continue; }
			double a = -o[k] / d[k], b = (s[k] - o[k]) / d[k];
			t = Math.max(t, Math.min(a, b)); t1 = Math.min(t1, Math.max(a, b));
		}
		if (t >= t1) return false;
		double e = t + 1e-6;
		int x = clamp((int) Math.floor(ox + dx * e), W), y = clamp((int) Math.floor(oy + dy * e), H), z = clamp((int) Math.floor(oz + dz * e), D);
		int sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1;
		double ax = Math.abs(1 / dx), ay = Math.abs(1 / dy), az = Math.abs(1 / dz);
		double mx = dx == 0 ? 1e30 : ((dx > 0 ? x + 1 : x) - ox) / dx, my = dy == 0 ? 1e30 : ((dy > 0 ? y + 1 : y) - oy) / dy, mz = dz == 0 ? 1e30 : ((dz > 0 ? z + 1 : z) - oz) / dz;
		while (t < t1) {
			int id = grid[(x * H + y) * D + z];
			if (id != 0) {
				if (h == null && full[id] && t > 1e-4) return true;
				float[] f = quads[id];
				double best = t1, px = ox - x, py = oy - y, pz = oz - z;
				int bq = -1, bc = 0;
				for (int q = 0; q < f.length; q += Q) {
					double dn = dx * f[q + 19] + dy * f[q + 20] + dz * f[q + 21];
					if (Math.abs(dn) < 1e-9 || (full[id] && dn > 0)) continue;
					double qx = f[q] - px, qy = f[q + 1] - py, qz = f[q + 2] - pz;
					double tt = (qx * f[q + 19] + qy * f[q + 20] + qz * f[q + 21]) / dn;
					if (tt < 1e-4 || tt > best + 1e-6) continue; // the later of two on the same spot wins: grass over its side
					double hx = dx * tt - qx, hy = dy * tt - qy, hz = dz * tt - qz;
					double l1 = f[q + 3] * f[q + 3] + f[q + 4] * f[q + 4] + f[q + 5] * f[q + 5], l2 = f[q + 6] * f[q + 6] + f[q + 7] * f[q + 7] + f[q + 8] * f[q + 8];
					double a = (hx * f[q + 3] + hy * f[q + 4] + hz * f[q + 5]) / l1, b = (hx * f[q + 6] + hy * f[q + 7] + hz * f[q + 8]) / l2;
					if (!(a > -1e-6 && a < 1.000001 && b > -1e-6 && b < 1.000001)) continue;
					int c = tex[(int) f[q + 15]][clamp((int) (f[q + 10] + f[q + 12] * a + f[q + 14] * b), 16) * 16 + clamp((int) (f[q + 9] + f[q + 11] * a + f[q + 13] * b), 16)];
					int al = c >>> 24;
					if (al < 250 && (al < 10 || rnd.nextInt(255) > al)) continue;
					best = tt; bq = q; bc = c;
				}
				if (bq >= 0) {
					if (h == null) return true;
					float sg = dx * f[bq + 19] + dy * f[bq + 20] + dz * f[bq + 21] > 0 ? -1 : 1;
					h.t = (float) best;
					h.nx = f[bq + 19] * sg; h.ny = f[bq + 20] * sg; h.nz = f[bq + 21] * sg;
					h.r = LIN[(bc >> 16) & 255] * lin(f[bq + 16]); h.g = LIN[(bc >> 8) & 255] * lin(f[bq + 17]); h.b = LIN[bc & 255] * lin(f[bq + 18]);
					h.glow = light[id][2] > 0;
					return true;
				}
			}
			if (mx < my && mx < mz) { x += sx; t = mx; mx += ax; if (x < 0 || x >= W) return false; }
			else if (my < mz) { y += sy; t = my; my += ay; if (y < 0 || y >= H) return false; }
			else { z += sz; t = mz; mz += az; if (z < 0 || z >= D) return false; }
		}
		return false;
	}

	static final float[] LIN = new float[256];
	static { for (int i = 0; i < 256; i++) LIN[i] = lin(i / 255f); }

	static int clamp(int v, int n) { return v < 0 ? 0 : v >= n ? n - 1 : v; }

	static float lin(float c) { return c >= 1 ? 1 : (float) Math.pow(c, 2.2); }

	static void shot(String[] a) throws IOException {
		int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]), spp = Integer.parseInt(a[3]);
		double fov = Double.parseDouble(a[4]), fog = Double.parseDouble(a[5]);
		double[] p = new double[6];
		for (int i = 0; i < 6; i++) p[i] = Double.parseDouble(a[6 + i]);
		double fx = p[3] - p[0], fy = p[4] - p[1], fz = p[5] - p[2], l = Math.sqrt(fx * fx + fy * fy + fz * fz);
		final double Fx = fx / l, Fy = fy / l, Fz = fz / l, rl = Math.hypot(Fx, Fz), Rx = -Fz / rl, Rz = Fx / rl;
		final double ux = -Rz * Fy, uy = Rz * Fx - Rx * Fz, uz = Rx * Fy, k = Math.tan(Math.toRadians(fov / 2)) * 2 / h;
		final double sl = Math.sqrt(.55 * .55 + .62 * .62 + .5 * .5), lx = -.55 / sl, ly = .62 / sl, lz = .5 / sl;
		final float[] mist = {.50f, .56f, .60f};
		int[] out = new int[w * h];
		IntStream.range(0, h).parallel().forEach(j -> {
			var r = new SplittableRandom(j * 7919L + 3);
			var hit = new Hit();
			for (int i = 0; i < w; i++) {
				double R = 0, Gg = 0, B = 0;
				for (int s = 0; s < spp; s++) {
					double sx = (i + r.nextDouble() - w / 2.) * k, sy = (h / 2. - j - r.nextDouble()) * k;
					double dx = Fx + Rx * sx + ux * sy, dy = Fy + uy * sy, dz = Fz + Rz * sx + uz * sy, dl = Math.sqrt(dx * dx + dy * dy + dz * dz);
					dx /= dl; dy /= dl; dz /= dl;
					double up = Math.max(0, dy), far = 400, cr = mist[0] * (1 - .25 * up), cg = mist[1] * (1 - .2 * up), cb = mist[2] * (1 - .12 * up);
					if (ray(p[0], p[1], p[2], dx, dy, dz, 400, hit, r)) {
						far = hit.t;
						double tr = Math.exp(-Math.pow(far * fog, 1.6));
						double x = p[0] + dx * far + hit.nx * 2e-3, y = p[1] + dy * far + hit.ny * 2e-3, z = p[2] + dz * far + hit.nz * 2e-3;
						double er = 2.2, eg = 2.4, eb = 2.6;
						if (!hit.glow) {
							// one ray to the overcast sky
							double u1 = r.nextDouble(), ph = r.nextDouble() * 2 * Math.PI, q = Math.sqrt(u1), c = Math.sqrt(1 - u1), tx = Math.abs(hit.ny) > .9 ? 1 : 0, ty = 1 - tx;
							double bx = ty * hit.nz, by = -tx * hit.nz, bz = tx * hit.ny - ty * hit.nx, bl = Math.sqrt(bx * bx + by * by + bz * bz);
							bx /= bl; by /= bl; bz /= bl;
							double ex = hit.ny * bz - hit.nz * by, ey = hit.nz * bx - hit.nx * bz, ez = hit.nx * by - hit.ny * bx, cs = q * Math.cos(ph), sn = q * Math.sin(ph);
							double ax = bx * cs + ex * sn + hit.nx * c, ay = by * cs + ey * sn + hit.ny * c, az = bz * cs + ez * sn + hit.nz * c;
							double sky = ray(x, y, z, ax, ay, az, 22, null, r) ? .13 : .55 + .45 * Math.max(0, ay);
							er = sky * .92; eg = sky; eb = sky * 1.1;
							double nl = hit.nx * lx + hit.ny * ly + hit.nz * lz;
							if (nl > 0 && !ray(x, y, z, lx + (r.nextDouble() - .5) * .25, ly + (r.nextDouble() - .5) * .25, lz + (r.nextDouble() - .5) * .25, 90, null, r)) { er += nl * .85; eg += nl * .84; eb += nl * .8; }
							for (float[] m : lamps) {
								double qx = m[0] - x, qy = m[1] - y, qz = m[2] - z, d2 = qx * qx + qy * qy + qz * qz;
								if (d2 > 144) continue;
								double d = Math.sqrt(d2), nd = (qx * hit.nx + qy * hit.ny + qz * hit.nz) / d;
								if (nd <= 0 || (d > .9 && ray(x, y, z, qx / d, qy / d, qz / d, d - .75, null, r))) continue;
								double f = nd * 3.2 / (1 + d2 * .35) * (1 - d / 12);
								er += f * m[3]; eg += f * m[4]; eb += f * m[5];
							}
						}
						cr = hit.r * er * tr + mist[0] * (1 - tr); cg = hit.g * eg * tr + mist[1] * (1 - tr); cb = hit.b * eb * tr + mist[2] * (1 - tr);
					}
					for (float[] m : lamps) { // their glow in the mist
						double qx = m[0] - p[0], qy = m[1] - p[1], qz = m[2] - p[2], t = qx * dx + qy * dy + qz * dz, d2 = qx * qx + qy * qy + qz * qz - t * t;
						if (t < 0 || t > far + 1.2 || d2 > 30) continue;
						double g = .10 / (1 + d2 * 1.6) * (1 - d2 / 30);
						cr += g * m[3]; cg += g * m[4]; cb += g * m[5];
					}
					R += cr; Gg += cg; B += cb;
				}
				out[j * w + i] = px(R / spp) << 16 | px(Gg / spp) << 8 | px(B / spp);
			}
		});
		var im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
		im.setRGB(0, 0, w, h, out, 0, w);
		javax.imageio.ImageIO.write(im, "png", new File(a[0]));
		System.out.println(a[0]);
	}

	static int px(double v) {
		v *= 1.12;
		v = v * (1 + v / 6) / (1 + v * .55) * 1.25;
		return (int) Math.min(255, Math.pow(Math.max(0, v), 1 / 2.2) * 255);
	}
}
