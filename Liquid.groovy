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
import groovy.transform.CompileStatic

@CompileStatic
class Liquid {
    static final double REACH = 2, ROOMY = 2, TICK = 0.04
    List<Drop> drops = []
    Set<List<Long>> solid = [] as Set
    Closure<Complex> gravity = { new Complex(1, 0) }
    double pressure = 4, time = 0

    void tick() {
        def pairs = neighbours(), down = gravity(time)
        for (drop in drops) {
            drop.crowd = drop.wall ? ROOMY : 1
            drop.push = down
        }
        for (pair in pairs) {
            def (Drop a, Drop b, double near) = pair
            a.crowd += near ** 2 * b.firmness
            b.crowd += near ** 2 * a.firmness
        }
        for (pair in pairs) {
            def (Drop a, Drop b, double near) = pair
            def apart = a.at - b.at
            double squeeze = pressure * Math.max(0, a.crowd + b.crowd - 2 * ROOMY)
            double drag = 0.15 * (a.viscosity + b.viscosity)
            def away = apart * (squeeze / Math.max(apart.abs(), 1e-6))
            def push = (away + (b.speed - a.speed) * drag) * near
            a.push += push * (b.firmness / a.crowd)
            b.push -= push * (a.firmness / b.crowd)
        }
        for (drop in drops) if (!drop.wall) move(drop)
        time += TICK
    }

    private void move(Drop drop) {
        drop.speed += drop.push * TICK
        def next = drop.at + drop.speed * TICK
        if (blocked(drop.at, next)) drop.speed *= -0.3 // a bounce
        else drop.at = next
    }

    /** In a solid wall, or slipping between two corners of one. */
    private boolean blocked(Complex from, Complex to) {
        long row = Math.round(to.re), column = Math.round(to.im)
        long oldRow = Math.round(from.re), oldColumn = Math.round(from.im)
        [row, column] in solid || [row, oldColumn] in solid && [oldRow, column] in solid
    }

    /** Pairs of drops within reach of each other, and how near, from 0 to 1. */
    private List<Tuple3<Drop, Drop, Double>> neighbours() {
        List<Tuple3<Drop, Drop, Double>> found = []
        Map<List<Integer>, List<Drop>> squares = [:]
        for (drop in drops) {
            int row = Math.floor(drop.at.re / REACH) as int
            int column = Math.floor(drop.at.im / REACH) as int
            for (r in row - 1..row + 1) for (c in column - 1..column + 1) {
                for (other in squares.getOrDefault([r, c], [])) {
                    double far = (drop.at - other.at).abs()
                    if (far >= REACH || drop.wall && other.wall) continue
                    found << Tuple.tuple(drop, other, 1 - far / REACH)
                }
            }
            squares.computeIfAbsent([row, column]) { [] } << drop
        }
        found
    }
}
