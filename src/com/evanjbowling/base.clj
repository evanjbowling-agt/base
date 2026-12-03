(ns com.evanjbowling.base
  (:require
   [com.evanjbowling.base.convert :as c]))

(defn- check-base
  [base]
  (when-not (and (integer? base) (<= 2 base))
    (throw (ex-info "base must be an integer >= 2" {:base base}))))

(defn to-base
  "Expand rational x >= 0 in integer base >= 2 as
  [integer prefix repetend]: lazy seqs of big-endian
  digits in [0, base), each a long (a BigInt when
  base exceeds Long/MAX_VALUE).

  x is integer.prefix followed by the repetend
  repeated forever. The integer part of 0 is (0) and
  a terminating expansion has an empty repetend, so
  (concat prefix (cycle repetend)) is the whole
  fraction. A repetend can be extremely long (1/p
  may repeat every p - 1 digits); consume it lazily.

  Floats go through rationalize, so 0.1 is 1/10."
  [x base]
  (when (neg? x)
    (throw (ex-info "x must be non-negative" {:x x})))
  (check-base base)
  (c/expand x base))

(defn from-base
  "Exact rational with [integer prefix repetend]
  digits in base; the inverse of to-base. Digits
  need not be canonical: [[0] [] [9]] is 1."
  [digits base]
  (check-base base)
  (c/collapse digits base))
