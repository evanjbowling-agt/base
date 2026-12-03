(ns com.evanjbowling.base
  (:require
   [com.evanjbowling.base.convert :as c]))

(defn to-base-seq
  "Convert decimal value to other base representation
  as a pair of sequences: a seq of values for the
  integer and a seq of values for the fraction. Note
  that the fraction sequence may be an infinite
  sequence."
  [d base]
  (c/rational-to-base d base))

(defn- check-base
  [base]
  (when-not (and (integer? base) (<= 2 base))
    (throw (ex-info "base must be an integer >= 2" {:base base}))))

(defn to-base
  "Expand x in base as [integer prefix repetend]:
  lazy seqs of big-endian digits."
  [x base]
  (when (neg? x)
    (throw (ex-info "x must be non-negative" {:x x})))
  (check-base base)
  (c/expand x base))

(defn from-base
  "Exact rational with [integer prefix repetend] digits
  in base; the inverse of to-base."
  [digits base]
  (check-base base)
  (c/collapse digits base))
