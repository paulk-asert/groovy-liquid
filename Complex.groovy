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
record Complex(double re, double im) {
    Complex plus(Complex c)    { new Complex(re + c.re, im + c.im) }
    Complex minus(Complex c)   { new Complex(re - c.re, im - c.im) }
    Complex multiply(double n) { new Complex(re * n, im * n) }
    Complex power(double n) {
        double size = Math.pow(abs(), n), turn = Math.atan2(im, re) * n
        new Complex(size * Math.cos(turn), size * Math.sin(turn))
    }
    double abs() { Math.hypot(re, im) }
}
