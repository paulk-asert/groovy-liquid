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
// Pours "Groovy" into a cup, and saves the frames of a film in out/latte
@Grab('io.github.beehive-lab:tornado-runtime:8.3.1-jdk22plus')
@Grab('io.github.beehive-lab:tornado-drivers-metal:8.3.1-jdk22plus') // for a Mac
import org.apache.groovy.util.JavaShell
import uk.ac.manchester.tornado.api.TaskGraph

import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.LinearGradientPaint
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

source = new File('Flood.java').text
tornado = new File(TaskGraph.protectionDomain.codeSource.location.toURI())
folder = File.createTempDir() // TornadoVM looks for the class as a file
new JavaShell(this.class.classLoader)
    .compileAllTo('Flood', ['-cp', tornado.path], source, folder.toPath())
Flood = new URLClassLoader([folder.toURI().toURL()] as URL[], this.class.classLoader)
    .loadClass('Flood')

(across, down) = [1080, 1350]

draw = { Closure how ->
    def picture = new BufferedImage(across, down, BufferedImage.TYPE_INT_ARGB)
    picture.createGraphics().with how
    picture.getRGB(0, 0, across, down, null, 0, across)
        .collect { (it >>> 24) > 128 ? it & 0xffffff : 0 } as int[]
}
word = draw {
    font = new Font('SansSerif', Font.BOLD, 285)
    paint = new LinearGradientPaint(20f, 0f, 1060f, 0f, [0f, 0.35f, 0.7f, 1f] as float[],
        ['#6b3410', '#b5651d', '#e0a868', '#fff1dc'].collect { Color.decode(it) } as Color[])
    drawString('Groovy', ((across - fontMetrics.stringWidth('Groovy')) / 2) as int, 270)
}
walls = draw {
    color = new Color(0xf2a600)
    stroke = new BasicStroke(9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    drawRect(3, 3, across - 7, down - 7)
    drawPolyline([20, 455, 455] as int[], [400, 690, 760] as int[], 3)
    drawPolyline([1060, 625, 625] as int[], [400, 690, 760] as int[], 3)
    drawPolyline([300, 330, 750, 780] as int[], [960, 1290, 1290, 960] as int[], 4)
    drawArc(705, 1010, 190, 190, -80, 175)
}

flood = Flood.newInstance(across, down, word, walls)
println "$flood.size drops"
frames = new File('out/latte')
frames.mkdirs()
330.times { n ->
    ImageIO.write(flood.tick(n ? 40 : 0).picture(), 'png', new File(frames, String.format('%04d.png', n)))
}
println "330 frames in $frames"
System.exit(0) // TornadoVM's threads would keep it going
