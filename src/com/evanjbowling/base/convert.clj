(ns com.evanjbowling.base.convert
  (:require
   [clojure.math.numeric-tower   :as math]))

(defn ^:private nd
  "Returns sequence of two values: numerator n
  and denominator d for input x."
  [x]
  (if (integer? x) [x 1]
      (let [r (rationalize x)]
        (if (integer? r) [r 1]
            ((juxt numerator denominator) r)))))

(defn max-exponent-index
  "Max exponent imdex in base zero to represent
  integer i in base b."
  [i b]
  (let [i (cond-> i (neg? i) (*' -1))]
    (loop [e 1, v 1N]
      (if (< i (*' v b))
        (dec e)
        (recur (inc e) (*' v b))))))

(defn int-seq
  "Lazy sequence of values to represent integer i
  in base b ordered in big endian."
  ([i b]
   (lazy-seq (int-seq i b (max-exponent-index i b))))
  ([i b e]
   (if (< e 0)
     []
     (if (< i (math/expt b e))
       (cons 0 (lazy-seq (int-seq i b (dec e))))
       (loop [d (- b 1)]
         (let [dv (*' d (math/expt b e))]
           (if (<= dv i)
             (cons d
                   (lazy-seq (int-seq (-' i dv)
                                      b
                                      (dec e))))
             (recur (dec d)))))))))

(defn fraction-seq
  [f b]
  (lazy-seq
   (let [f' (*' f b)]
     (if-not (ratio? f')
       [f']
       (let [[n d] (nd f')]
         (cons (quot n d)
               (fraction-seq (/ (rem n d) d) b)))))))

(defn rational-to-base
  [r b]
  (let [[n d] (nd r)]
    [(int-seq (quot n d) b)
     (fraction-seq (/ (rem n d) d) b)]))

(defn integer-digits
  "Lazy big-endian digits of integer n >= 0 in
  base b; (0) when n is zero."
  [n b]
  (lazy-seq
   (if (zero? n)
     '(0)
     (let [top (->> (iterate #(*' % b) 1)
                    (take-while #(<= % n))
                    last)]
       ((fn step [n p]
          (lazy-seq
           (when (pos? p)
             (cons (quot n p) (step (rem n p) (quot p b))))))
        n top)))))

(defn- ratio-parts
  "Numerator and denominator of x as an exact
  rational in lowest terms."
  [x]
  (let [r (rationalize x)]
    (if (ratio? r)
      [(numerator r) (denominator r)]
      [r 1])))

(defn- fraction-digits
  "Lazy digits of r/d in base b by long division,
  ending when the remainder reaches zero."
  [r d b]
  (lazy-seq
   (when (pos? r)
     (let [x (*' r b)]
       (cons (quot x d) (fraction-digits (rem x d) d b))))))

(defn- gcd
  [a b]
  (.gcd (biginteger a) (biginteger b)))

(defn- repetend-digits
  "Lazy digits of s/m in base b, where gcd(m, b) = 1.
  b is a unit mod m, so the remainders form a pure
  cycle: the repetend ends when one returns to s."
  [s m b]
  (letfn [(step [r]
            (lazy-seq
             (let [x (*' r b)
                   r' (rem x m)]
               (cons (quot x m)
                     (when-not (== r' s) (step r'))))))]
    (if (zero? s) () (step s))))

(defn split-denominator
  "[mu d2] for denominator d in base b, where d = d1*d2,
  every prime factor of d1 divides b and gcd(d2, b) = 1.
  mu, the least k with d1 | b^k, is the prefix length.
  Dividing out gcd(m, b) until m shares nothing with b
  takes mu steps and leaves d2; no factoring needed."
  [d b]
  (loop [m d, mu 0]
    (let [g (gcd m b)]
      (if (== 1 g)
        [mu m]
        (recur (quot m g) (inc mu))))))

(defn expand
  [x b]
  (let [[n d] (ratio-parts x)
        a (rem n d)
        [mu d2] (split-denominator d b)
        ;; after mu digits the remainder a*b^mu mod d is a
        ;; multiple of d/d2, leaving the purely periodic s/d2
        r (mod (*' a (.modPow (biginteger b) (biginteger mu) (biginteger d))) d)
        digit (if (<= b Long/MAX_VALUE) long bigint)]
    (mapv #(map digit %)
          [(integer-digits (quot n d) b)
           (take mu (fraction-digits a d b))
           (repetend-digits (quot r (quot d d2)) d2 b)])))

(defn- digits-value
  "Integer whose big-endian digits in base b are ds."
  [ds b]
  (reduce #(+' (*' %1 b) %2) 0 ds))

(defn- power
  [b k]
  (reduce *' 1 (repeat k b)))

(defn collapse
  "Exact rational with [integer prefix repetend] digits
  in base b: I + (P + R/(b^lambda - 1))/b^mu."
  [[i p r] b]
  (let [repetend (if (seq r)
                   (/ (digits-value r b) (dec' (power b (count r))))
                   0)]
    (+' (digits-value i b)
        (/ (+' (digits-value p b) repetend)
           (power b (count p))))))

