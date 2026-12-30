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
class Pour {
    // all the ways to fill in four quarters
    static final String BLOCKS = ' ▘▝▀▖▌▞▛▗▚▐▜▄▙▟█'
    static final String ASCII = ' `\'",|//.\\|\\_\\/#'
    private String solid = '#', ink = BLOCKS, scene
    private Map<String, Map> kinds = [:]
    private int rows, columns
    final Liquid liquid = new Liquid()

    void walls(String symbols) { solid = symbols }
    void leaky(Map how = [:], String symbols) { liquid(how + [wall: true], symbols) }
    void liquid(Map how, String letters) { letters.each { kinds[it] = how } }
    void ink(String quarters) { ink = quarters }
    void pressure(double amount) { liquid.pressure = amount }
    void gravity(Closure<Complex> changes) { liquid.gravity = changes }
    void scene(String text) { scene = text }

    static Pour pour(@DelegatesTo(Pour) Closure description) {
        def pour = new Pour()
        pour.with description
        pour.fill()
        pour
    }

    private void fill() {
        def lines = scene.readLines()
        (rows, columns) = [lines.size(), lines*.size().max()]
        lines.eachWithIndex { line, row ->
            line.eachWithIndex { letter, column ->
                if (letter == ' ') return
                boolean wall = solid.contains(letter)
                def kind = wall ? [wall: true, firmness: 3] : kinds[letter] ?: [:]
                for (half in [2 * row, 2 * row + 1]) {
                    def at = new Complex(half, column)
                    liquid.drops << new Drop([letter: letter, at: at] + kind)
                    if (wall) liquid.solid << [half as long, column as long]
                }
            }
        }
    }

    Pour run(Number seconds) {
        def until = liquid.time + seconds
        while (liquid.time < until) liquid.tick()
        this
    }

    String text(boolean colours = false) {
        def wet = new Drop[2 * rows][2 * columns]
        def depth = new double[2 * rows][2 * columns]
        for (drop in liquid.drops) if (!drop.wall) {
            if (ink == ASCII) { // just the quarters around the nearest corner of a letter
                int down = 2 * Math.round(drop.at.re / 2 + 0.25)
                int across = 2 * Math.floor(drop.at.im) + 2
                for (row in down - 1..down) for (column in across - 1..across)
                    if (row in 0..<2 * rows && column in 0..<2 * columns) wet[row][column] = drop
                continue
            }
            int top = Math.round(drop.at.re), left = Math.round(2 * drop.at.im)
            for (row in top - 1..top + 1) for (column in left - 2..left + 3) {
                if (row !in 0..<2 * rows || column !in 0..<2 * columns) continue
                double far = (drop.at - new Complex(row, column / 2 - 0.25)).abs()
                if (far < 1.5) depth[row][column] += (1 - far / 1.5) ** 2
                if (depth[row][column] > 0.25) wet[row][column] = drop
            }
        }
        def page = (0..<rows).collect { row ->
            (0..<columns).collect { column ->
                def left = 2 * column
                def quarters = [2 * row, 2 * row + 1].collectMany { wet[it][left..left + 1] }
                def drop = quarters.find()
                def block = ink[(0..3).sum { quarters[it] ? 1 << it : 0 }]
                colours && drop ? "\033[${drop.colour}m$block\033[0m" : block
            }
        }
        for (drop in liquid.drops) if (drop.wall) {
            page[(drop.at.re / 2) as int][drop.at.im as int] = drop.letter
        }
        page*.join().join('\n')
    }
}
