# groovy-liquid

Companion code for the Apache Groovy blog post
[Liquid Groovy: pouring coffee, code and 73,000 drops](https://groovy.apache.org/blog/groovy-liquid).

It's a small liquid simulator which turns text into coffee and pours it, and a quicker one which does the same with pixels, on a GPU if you like.
There are also two notebooks,
[pour](https://github.com/paulk-asert/groovy-jupyter/blob/main/notebooks/pour.ipynb) and
[flood](https://github.com/paulk-asert/groovy-jupyter/blob/main/notebooks/flood.ipynb), which go further.

## In a terminal

These need Groovy 4 or later, and nothing else. There's nothing to build. Run them from this folder, as that's where Groovy finds the classes:

| Command | What |
|---|---|
| `groovy funnel.groovy` | pours thin water through a funnel and lets it slosh, drawn with ASCII, until you press Ctrl+C |
| `groovy brew.groovy` | makes coffee, with filter paper, until you press Ctrl+C |
| `groovy papers.groovy` | tries four kinds of filter paper, and prints how much gets through |
| `groovy dryer.groovy` | tumbles some of the simulator's own code, until you press Ctrl+C |

## With a GPU

These need JDK 22 or later, and get [TornadoVM](https://www.tornadovm.org) 8.3.1 the first time you run them.
We used Groovy 6.0.2 and JDK 25 on a Mac with an M4 Pro.

| Command | What |
|---|---|
| `groovy race.groovy gpu` | times a tick with 73,079 drops. Instead of `gpu`, it can be `cores`, `core` or `readable` |
| `groovy latte.groovy` | pours "Groovy" into a cup, and saves 330 frames in `out/latte` |

To make a film of the frames with [FFmpeg](https://ffmpeg.org):

```
ffmpeg -framerate 30 -i out/latte/%04d.png -pix_fmt yuv420p latte.mp4
```

The scripts ask for TornadoVM's Metal driver, which is for Macs. Elsewhere, try `tornado-drivers-opencl` in its place. We haven't.

## Layout

| Path | What |
|---|---|
| `Complex.groovy` | a number for a place, a speed or a push |
| `Drop.groovy`, `Liquid.groovy` | the three rules |
| `Pour.groovy` | the language for describing a scene, and drawing it with text |
| `Flood.java` | the quick version, for one core, all of them or a GPU |

The post puts the first four in one file with `funnel.groovy`, and then `brew.groovy`. The code is the same.

## Credits

* The idea is Yusuke Endoh's, from [ASCII fluid dynamics](https://www.ioccc.org/2012/endoh1/index.html), a winner of the
  International Obfuscated C Code Contest of 2012. So are pouring a program's own source, drawing liquid with a keyboard's characters, complex numbers with down as the real part,
  sideways gravity, and our values for gravity, pressure and viscosity. In turn, his notes thank his wife, @hirekoke, for teaching him the method.
  The code here is our own, and doesn't use his.
* Smoothed-particle hydrodynamics is from [Gingold and Monaghan](https://doi.org/10.1093/mnras/181.3.375) and
  [Lucy](https://doi.org/10.1086/112164), both in 1977.
* [TornadoVM](https://github.com/beehive-lab/TornadoVM) is from the Beehive Lab at the University of Manchester.

## License

The code is under the [Apache License 2.0](LICENSE).
