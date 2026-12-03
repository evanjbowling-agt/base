(ns com.evanjbowling.base.convert)

(defn- ratio-parts
  "Numerator and denominator of x as an exact
  rational in lowest terms."
  [x]
  (let [r (rationalize x)]
    (if (ratio? r)
      [(numerator r) (denominator r)]
      [r 1])))

(defn- gcd
  [a b]
  (.gcd (biginteger a) (biginteger b)))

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

(defn- long-division
  "Lazy digits of r/d in base b by long division."
  [r d b]
  (lazy-seq
   (let [x (*' r b)]
     (cons (quot x d) (long-division (rem x d) d b)))))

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
  "[integer prefix repetend] lazy digit seqs of
  rational x >= 0 in integer base b >= 2."
  [x b]
  (let [[n d] (ratio-parts x)
        a (rem n d)
        [mu d2] (split-denominator d b)
        ;; the remainder after the prefix, a*b^mu mod d, is a
        ;; multiple of d/d2: the tail is the purely periodic s/d2
        s (quot (mod (*' a (.modPow (biginteger b) (biginteger mu) (biginteger d))) d)
                (quot d d2))
        digit (if (<= b Long/MAX_VALUE) long bigint)]
    (mapv #(map digit %)
          [(integer-digits (quot n d) b)
           (take mu (long-division a d b))
           (repetend-digits s d2 b)])))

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
