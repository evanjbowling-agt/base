# base
[![Build Status](https://travis-ci.org/evanjbowling/base.svg?branch=master)](https://travis-ci.org/evanjbowling/base)
[![Dependencies Status](https://versions.deps.co/evanjbowling/base/status.svg)](https://versions.deps.co/evanjbowling/base)

[![Clojars Project](https://img.shields.io/clojars/v/com.evanjbowling/base.svg)](https://clojars.org/com.evanjbowling/base)

A tiny Clojure library for converting decimals to different base representations.

## Quick Start

```bash
clj -Sdeps '{:deps {com.evanjbowling/base {:mvn/version "0.1.0"}}}' \
    -e "(require '[com.evanjbowling.base :as b])(prn (b/to-base 22/7 10))"
```
Output:
```bash
[(3) () (1 4 2 8 5 7)]
```

## Install

Leiningen/Boot:

```clojure
[com.evanjbowling/base "0.1.0"]
```

Clojure CLI/deps.edn:

```clojure
com.evanjbowling/base {:mvn/version "0.1.0"}
```

## Use

Review the [Docs](https://evanjbowling.github.io/base/doc/).

```clojure
(require '[com.evanjbowling.base :as b])
```

`to-base` expands a non-negative rational in an integer base >= 2 as `[integer prefix repetend]`, a vector of three lazy sequences of digits:

```clojure
(b/to-base 22/7 10)  ; [(3) () (1 4 2 8 5 7)]  3.(142857)
(b/to-base 1/6 10)   ; [(0) (1) (6)]           0.1(6)
(b/to-base 1.25M 2)  ; [(1) (0 1) ()]          1.01
(b/to-base 255 16)   ; [(15 15) () ()]         FF
(b/to-base 1/7 1000) ; [(0) () (142 857)]
```

* Digits are big-endian longs in `[0, base)`, or BigInts when the base exceeds `Long/MAX_VALUE`.
* The integer part of 0 is `(0)` and a terminating expansion has an empty repetend, so `(concat prefix (cycle repetend))` is the whole fraction.
* The expansion is canonical: the prefix and repetend are as short as possible, and the repetend is never all `base - 1`.
* Floats go through `rationalize`, so `0.1` is `1/10`. Negative numbers throw; expand the absolute value and handle the sign yourself.

A repetend can be very long (`1/p` may repeat every `p - 1` digits), so take what you need:

```clojure
(count (nth (b/to-base 1/97 10) 2))        ; 96
(take 8 (nth (b/to-base 1/1000003 10) 2)) ; (0 0 0 0 0 0 9 9)
```

`from-base` is the exact inverse, and accepts non-canonical digits:

```clojure
(b/from-base [[0] [1] [6]] 10)       ; 1/6
(b/from-base (b/to-base 22/7 10) 10) ; 22/7
(b/from-base [[0] [] [9]] 10)        ; 1
```

### How it works

Write `x = q + a/d` in lowest terms and split `d = d1 * d2`, where every prime factor of `d1` divides the base `b` and `gcd(d2, b) = 1`.

* The prefix length μ is the least `k` with `d1 | b^k`. Repeatedly dividing `gcd(m, b)` out of `d` takes exactly μ steps and leaves `d2`, so nothing has to be factored.
* The repetend length λ is the multiplicative order of `b` modulo `d2`. Because `b` is a unit mod `d2`, long division's remainders cycle back to where the repetend started, so the repetend is generated lazily and ends exactly there, without cycle-detection memory.

## TODO

* proper docs
* string rendering on top of `to-base`, with the common alphabets in `format.clj`
* branch with spec usage

## Dedicate

This library is dedicated to the second sentence of the second paragraph of sections 5.1 and 5.2 on page 11 of rfc6234.

## License

Copyright © 2019 Evan Bowling

Distributed under the Eclipse Public License version 1.0.
