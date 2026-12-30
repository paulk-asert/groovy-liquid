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
// How long is a tick? Give it one of: readable, core, cores, gpu
@Grab('io.github.beehive-lab:tornado-runtime:8.3.1-jdk22plus')
@Grab('io.github.beehive-lab:tornado-drivers-metal:8.3.1-jdk22plus') // for a Mac
import org.apache.groovy.util.JavaShell
import uk.ac.manchester.tornado.api.TaskGraph

import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.GradientPaint
import java.awt.image.BufferedImage

source = new File('Flood.java').text
tornado = new File(TaskGraph.protectionDomain.codeSource.location.toURI())
folder = File.createTempDir() // TornadoVM looks for the class as a file
new JavaShell(this.class.classLoader)
    .compileAllTo('Flood', ['-cp', tornado.path], source, folder.toPath())
Flood = new URLClassLoader([folder.toURI().toURL()] as URL[], this.class.classLoader)
    .loadClass('Flood')

(across, down) = [960, 540]

draw = { Closure how ->
    def picture = new BufferedImage(across, down, BufferedImage.TYPE_INT_ARGB)
    picture.createGraphics().with how
    picture.getRGB(0, 0, across, down, null, 0, across)
        .collect { (it >>> 24) > 128 ? it & 0xffffff : 0 } as int[]
}
word = draw {
    font = new Font('SansSerif', Font.BOLD, 250)
    paint = new GradientPaint(0, 40, new Color(0x7fd1ff), across, 260, new Color(0x1f6fb2))
    drawString('Groovy', 20, 250)
}
walls = draw {
    color = new Color(0xf2a600)
    stroke = new BasicStroke(4)
    drawRect(3, 3, across - 7, down - 7)
    drawLine(200, 330, 360, 400)
    drawLine(700, 330, 540, 400)
}

time = { int warmUp, int ticks, Closure tick ->
    tick(warmUp)
    def start = System.nanoTime()
    tick(ticks)
    println "$who: ${((System.nanoTime() - start) / (ticks * 1e6)).round(2)} ms a tick"
}
who = args ? args[0] : 'gpu'
if (who == 'readable') {
    def liquid = new Liquid()
    def add = { int p, Map how -> liquid.drops << new Drop([at: new Complex(p.intdiv(across), p % across)] + how) }
    word.eachWithIndex { colour, p -> if (colour && !walls[p]) add(p, [:]) }
    walls.eachWithIndex { colour, p ->
        if (!colour) return
        add(p, [wall: true, firmness: 3])
        liquid.solid << [p.intdiv(across) as long, p % across as long]
    }
    println "${liquid.drops.size()} drops"
    time(30, 40) { n -> n.times { liquid.tick() } }
} else {
    assert who in ['core', 'cores', 'gpu']
    def flood = Flood.newInstance(across, down, word, walls)
    flood.where = who
    println "$flood.size drops"
    time(300, 700) { n -> flood.tick(n) }
}
System.exit(0) // TornadoVM's threads would keep it going
