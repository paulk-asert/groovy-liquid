/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
import java.lang.foreign.MemorySegment;
import uk.ac.manchester.tornado.api.*;
import uk.ac.manchester.tornado.api.annotations.Parallel;
import uk.ac.manchester.tornado.api.enums.DataTransferMode;
import uk.ac.manchester.tornado.api.math.TornadoMath;
import uk.ac.manchester.tornado.api.types.arrays.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import java.util.stream.IntStream;

/** A drop for every pixel. */
public class Flood {
    static final int X = 0, Y = 1, VX = 2, VY = 3; // where a drop's four numbers are

    /** The number of the 2 x 2 square a place is in. There's a spare one at each edge. */
    static int square(float x, float y, int wide) { return ((int) (y / 2) + 1) * wide + (int) (x / 2) + 1; }

    /** How crowded is it around this drop? */
    static void crowd(int me, FloatArray drops, FloatArray firm, FloatArray crowd, IntArray first, int wide) {
        float x = drops.get(4 * me + X), y = drops.get(4 * me + Y), sum = 0;
        int square = square(x, y, wide);
        for (int row = square - wide; row <= square + wide; row += wide) {
            int last = first.get(row + 2);
            for (int other = first.get(row - 1); other < last; other++) {
                float dx = x - drops.get(4 * other + X), dy = y - drops.get(4 * other + Y);
                float near = TornadoMath.max(0f, 1 - TornadoMath.sqrt(dx * dx + dy * dy) / 2);
                sum += near * near * firm.get(other);
            }
        }
        crowd.set(me, sum);
    }

    /** Which way is this drop pushed, and where does it get to? */
    static void move(int me, FloatArray drops, FloatArray firm, FloatArray crowd, IntArray first, IntArray solid, FloatArray rules,
                     FloatArray next, int wide, int across) {
        float x = drops.get(4 * me + X), y = drops.get(4 * me + Y), vx = drops.get(4 * me + VX), vy = drops.get(4 * me + VY);
        float mine = crowd.get(me), pressure = rules.get(0), viscosity = rules.get(1), tick = rules.get(2), pushX = rules.get(3), pushY = rules.get(4);
        int square = square(x, y, wide);
        if (firm.get(me) < 2) {
            for (int row = square - wide; row <= square + wide; row += wide) {
                int last = first.get(row + 2);
                for (int other = first.get(row - 1); other < last; other++) {
                    float dx = x - drops.get(4 * other + X), dy = y - drops.get(4 * other + Y);
                    float far = TornadoMath.max(1e-6f, TornadoMath.sqrt(dx * dx + dy * dy)), near = TornadoMath.max(0f, 1 - far / 2);
                    float squeeze = pressure * TornadoMath.max(0f, mine + crowd.get(other) - 4.7f) / far;
                    float much = near * firm.get(other) / mine;
                    pushX += much * (dx * squeeze + (drops.get(4 * other + VX) - vx) * viscosity);
                    pushY += much * (dy * squeeze + (drops.get(4 * other + VY) - vy) * viscosity);
                }
            }
            vx += pushX * tick;
            vy += pushY * tick;
            float slower = TornadoMath.min(1f, 0.5f / TornadoMath.max(1e-6f, TornadoMath.sqrt(vx * vx + vy * vy) * tick)); // half a pixel a tick, at most
            vx *= slower;
            vy *= slower;
            float toX = x + vx * tick, toY = y + vy * tick;
            if (solid.get((int) (toY + 0.5f) * across + (int) (toX + 0.5f)) == 1) {
                vx *= -0.3f; // a bounce
                vy *= -0.3f;
            } else {
                x = toX;
                y = toY;
            }
        }
        next.set(4 * me + X, x);
        next.set(4 * me + Y, y);
        next.set(4 * me + VX, vx);
        next.set(4 * me + VY, vy);
    }

    // the same for every drop. On a GPU, @Parallel shares a loop out among its workers
    static void crowds(FloatArray drops, FloatArray firm, FloatArray crowd, IntArray first, int wide, int size) {
        for (@Parallel int me = 0; me < size; me++) crowd(me, drops, firm, crowd, first, wide);
    }

    static void moves(FloatArray drops, FloatArray firm, FloatArray crowd, IntArray first, IntArray solid, FloatArray rules,
                      FloatArray next, int wide, int across, int size) {
        for (@Parallel int me = 0; me < size; me++) move(me, drops, firm, crowd, first, solid, rules, next, wide, across);
    }

    public final int across, down, size;
    private final int wide;
    private final FloatArray drops, firm, crowd, next, rules = FloatArray.fromElements(4, 2.4f, 0.08f, 0, 0.05f);
    private final IntArray first, solid;
    private int[] colours, spare;
    private final int[] squareOf, count;
    private float[] now;
    private final float[] sorted, firms;
    private final TornadoExecutionPlan plan;
    public String where = "gpu"; // or cores, or core
    public int ticks;

    /** Pixels for the drops and the walls: 0 where there aren't any, or else a colour. */
    public Flood(int across, int down, int[] wet, int[] walls) {
        this.across = across;
        this.down = down;
        wide = across / 2 + 3;
        size = (int) (IntStream.of(wet).filter(p -> p != 0).count() + IntStream.of(walls).filter(p -> p != 0).count());
        drops = new FloatArray(4 * size); next = new FloatArray(4 * size); firm = new FloatArray(size); crowd = new FloatArray(size);
        first = new IntArray(wide * (down / 2 + 3)); solid = new IntArray(across * down);
        colours = new int[size]; spare = new int[size]; squareOf = new int[size]; count = new int[first.getSize() + 1];
        now = new float[4 * size]; sorted = new float[4 * size]; firms = new float[size];
        for (int p = 0, n = 0; p < wet.length; p++) {
            solid.set(p, walls[p] != 0 ? 1 : 0);
            if (walls[p] == 0 && wet[p] == 0) continue;
            now[4 * n + X] = p % across;
            now[4 * n + Y] = p / across;
            firms[n] = walls[p] != 0 ? 3 : 1;
            colours[n++] = walls[p] != 0 ? walls[p] : wet[p];
        }
        var everyTime = DataTransferMode.EVERY_EXECUTION;
        var tasks = new TaskGraph("flood")
            .transferToDevice(DataTransferMode.FIRST_EXECUTION, solid)
            .transferToDevice(everyTime, drops, firm, first, rules)
            .task("crowds", Flood::crowds, drops, firm, crowd, first, wide, size)
            .task("moves", Flood::moves, drops, firm, crowd, first, solid, rules, next, wide, across, size)
            .transferToHost(everyTime, next);
        plan = new TornadoExecutionPlan(tasks.snapshot());
    }

    public void gravity(double x, double y) { rules.set(3, (float) x); rules.set(4, (float) y); }

    /** Puts the drops in order of the 2 x 2 square each is in, so its neighbours are easy to find. */
    private void sort() {
        Arrays.fill(count, 0);
        for (int i = 0; i < size; i++) count[(squareOf[i] = square(now[4 * i + X], now[4 * i + Y], wide)) + 1]++;
        for (int s = 1; s < count.length; s++) count[s] += count[s - 1];
        MemorySegment.copy(MemorySegment.ofArray(count), 0, first.getSegment(), 0, 4L * first.getSize());
        float[] newFirms = new float[size];
        for (int i = 0; i < size; i++) {
            int to = count[squareOf[i]]++;
            System.arraycopy(now, 4 * i, sorted, 4 * to, 4);
            newFirms[to] = firms[i];
            spare[to] = colours[i];
        }
        System.arraycopy(newFirms, 0, firms, 0, size);
        int[] was = colours; colours = spare; spare = was;
        MemorySegment.copy(MemorySegment.ofArray(sorted), 0, drops.getSegment(), 0, 16L * size);
        MemorySegment.copy(MemorySegment.ofArray(firms), 0, firm.getSegment(), 0, 4L * size);
    }

    public Flood tick(int times) {
        for (int t = 0; t < times; t++, ticks++) {
            sort();
            if (where.equals("gpu")) {
                plan.execute();
            } else if (where.equals("cores")) {
                IntStream.range(0, size).parallel().forEach(me -> crowd(me, drops, firm, crowd, first, wide));
                IntStream.range(0, size).parallel().forEach(me -> move(me, drops, firm, crowd, first, solid, rules, next, wide, across));
            } else {
                crowds(drops, firm, crowd, first, wide, size);
                moves(drops, firm, crowd, first, solid, rules, next, wide, across, size);
            }
            MemorySegment.copy(next.getSegment(), 0, MemorySegment.ofArray(now), 0, 16L * size);
        }
        return this;
    }

    public BufferedImage picture() {
        var picture = new BufferedImage(across, down, BufferedImage.TYPE_INT_RGB);
        int[] pixels = ((DataBufferInt) picture.getRaster().getDataBuffer()).getData();
        Arrays.fill(pixels, 0x0d1b2a);
        for (int i = 0; i < size; i++) {
            int at = (int) (now[4 * i + Y] + 0.5f) * across + (int) (now[4 * i + X] + 0.5f);
            if (firms[i] < 2) pixels[at] = pixels[at + 1] = colours[i];
        }
        for (int i = 0; i < size; i++) if (firms[i] > 2) pixels[(int) now[4 * i + Y] * across + (int) now[4 * i + X]] = colours[i];
        return picture;
    }
}
