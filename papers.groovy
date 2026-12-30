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
// How much coffee has reached the cup, for four kinds of filter paper?
brew = { fine -> Pour.pour {
    walls '╲╱│└─┘┐'
    leaky ':', firmness: fine
    liquid 'coffee', colour: '38;5;130'
    scene """\
╲ coffeecoffeecoffeecoff ╱
 ╲ coffeecoffeecoffeeco ╱
  ╲ coffeecoffeecoffee ╱
   ╲ coffeecoffeecoff ╱
    ╲ coffeecoffeeco ╱
     ╲ coffeecoffee ╱
      ╲::::::::::::╱


    │                │
    │                │──┐
    │                │  │
    │                │  │
    │                │──┘
    └────────────────┘"""
} }

println 'firmness   60 s  120 s  240 s'
[0.5, 1, 1.5, 2].parallelStream().map { fine ->
    def pot = brew(fine), drops = pot.liquid.drops.findAll { !it.wall }
    def cup = [60, 60, 120].collect { seconds ->
        pot.run(seconds)
        Math.round(100 * drops.count { it.at.re >= 18 } / drops.size()) + '%'
    }
    fine.toString().padRight(8) + cup*.padLeft(7).join()
}.toList().each { println it }
