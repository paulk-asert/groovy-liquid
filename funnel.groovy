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
water = Pour.pour {
    walls '╲╱│└─┘'
    liquid 'water', viscosity: 1
    ink ASCII
    scene """\
╲ waterwaterwaterwaterwa ╱
 ╲ waterwaterwaterwater ╱
  ╲ waterwaterwaterwat ╱
   ╲ waterwaterwaterw ╱
    ╲ waterwaterwate ╱
     ╲ waterwaterwa ╱
      ╲            ╱
       ╲          ╱
        ╲        ╱
         │      │

    │                              │
    │                              │
    │                              │
    │                              │
    │                              │
    │                              │
    └──────────────────────────────┘"""
}

print '\033[2J' // clears the screen
while (true) {
    println '\033[H' + water.text()
    water.run(0.2)
    sleep 30
}
