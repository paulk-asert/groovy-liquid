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
// Some of the simulator's own code, in a tumble dryer. Only gravity turns
i = new Complex(0, 1)
assert (i ** 2 - new Complex(-1, 0)).abs() < 1e-9 // the famous one

lines = new File('Liquid.groovy').readLines()
start = lines.findIndexOf { it.contains('double squeeze') }
code = lines[start..<start + 9]*.trim() + [''] * 4
edge = '═' * 64

tumbler = Pour.pour {
    walls '╔═╗║╚╝'
    gravity { t -> i ** (t / 20) }
    scene((["╔$edge╗"] + code.collect { "║${it.take(64).padRight(64)}║" } + ["╚$edge╝"]).join('\n'))
}

print '\033[2J' // clears the screen
while (true) {
    println '\033[H' + tumbler.text(true)
    tumbler.run(0.2)
    sleep 30
}
