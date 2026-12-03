(ns com.evanjbowling.base-test
  (:require
   [clojure.test                    :refer [deftest testing is are use-fixtures]]
   [clojure.test.check.clojure-test :refer [defspec]]
   [clojure.test.check.generators   :as gen]
   [clojure.test.check.properties   :as prop]
   [com.evanjbowling.base           :as b]))

;; keep failure reports short when they include long digit seqs
(use-fixtures :each (fn [f] (binding [*print-length* 64] (f))))

(def ^:private digit-limit 10000)

(defn- expansion
  "(b/to-base x base) with each part realized as a vector
  of at most digit-limit digits. On Clojure 1.8 comparing
  a vector to a lazy seq realizes the whole seq, so a
  runaway part would otherwise exhaust the heap."
  [x base]
  (mapv #(vec (take digit-limit %)) (b/to-base x base)))

(deftest test-to-base-integers
  (are [x base expected] (= expected (expansion x base))
    0       10 [[0] [] []]
    7       2  [[1 1 1] [] []]
    255     16 [[15 15] [] []]
    1000    10 [[1 0 0 0] [] []]
    1048576 2  [(cons 1 (repeat 20 0)) [] []]))

(deftest test-to-base-terminating
  (are [x base expected] (= expected (expansion x base))
    5/4      2  [[1] [0 1] []]
    1.25M    10 [[1] [2 5] []]
    1/8      4  [[0] [0 2] []]
    25.5M    16 [[1 9] [8] []]
    1.23456M 5  [[1] [1 0 4 1 3] []]
    1.23456M 10 [[1] [2 3 4 5 6] []]))

(deftest test-to-base-repeating
  (are [x base expected] (= expected (expansion x base))
    1/3   10   [[0] [] [3]]
    1/3   2    [[0] [] [0 1]]
    22/7  10   [[3] [] [1 4 2 8 5 7]]
    1/7   1000 [[0] [] [142 857]]
    1.25M 3    [[1] [] [0 2]]
    25.2M 2    [[1 1 0 0 1] [] [0 0 1 1]]
    25.2M 4    [[1 2 1] [] [0 3]]
    25.2M 8    [[3 1] [] [1 4 6 3]]
    25.2M 12   [[2 1] [] [2 4 9 7]]
    25.2M 16   [[1 9] [] [3]]))

(deftest test-to-base-mixed
  (are [x base expected] (= expected (expansion x base))
    1/6   10 [[0] [1] [6]]
    1/12  10 [[0] [0 8] [3]]
    7/12  10 [[0] [5 8] [3]]
    1/28  10 [[0] [0 3] [5 7 1 4 2 8]]
    22/15 10 [[1] [4] [6]]
    1/6   2  [[0] [0] [0 1]]
    1/6   4  [[0] [0] [2]]
    1/224 12 [[0] [0 0 7] [8 6 10 3 5 1]]))

(deftest test-to-base-period-is-multiplicative-order
  (testing "1.23456 = 1 + 733/5^5, so in bases coprime to 5
  the repetend length is the order of the base mod 3125"
    (are [base period first-ten]
         (let [[i p r] (expansion 1.23456M base)]
           (= [[1] [] period first-ten]
              [i p (count r) (take 10 r)]))
      2  2500 [0 0 1 1 1 1 0 0 0 0]
      4  1250 [0 3 3 0 0 0 3 0 0 1]
      8  2500 [1 7 0 0 6 0 3 7 6 2]
      12 2500 [2 9 9 3 10 0 4 10 7 4]
      16 625  [3 12 0 12 1 15 12 8 15 3])))

(deftest test-to-base-digit-types
  (testing "digits are longs when the base fits in a long"
    (are [x base] (every? #(instance? Long %) (apply concat (expansion x base)))
      22/7                  10
      1/224                 12
      1.23456M              16
      (*' 3 Long/MAX_VALUE) 10))
  (testing "digits are BigInts when the base exceeds Long/MAX_VALUE"
    (let [base (*' 2 (inc' Long/MAX_VALUE))]
      (is (= [[255] [] []] (expansion 255 base)))
      (is (= [[1 5] [] []] (expansion (+' base 5) base)))
      (is (= [[0] [] [(quot (dec' base) 3)]] (expansion 1/3 base)))
      (is (every? #(instance? clojure.lang.BigInt %)
                  (mapcat #(apply concat (expansion % base)) [255 1/3]))))))

(deftest test-to-base-is-lazy
  (testing "parts are unrealized lazy seqs"
    (are [x] (every? #(and (instance? clojure.lang.LazySeq %) (not (realized? %)))
                     (b/to-base x 10))
      0 1/4 1/6 22/7))
  (testing "a repetend is consumed incrementally"
    ;; p = 2q + 1 with q prime, so the period of 1/p is q or 2q:
    ;; about 5*10^29 digits, far too many to realize
    (let [p 1000000000000000000000000001783N
          head (future (doall (take 40 (nth (b/to-base (/ 1 p) 10) 2))))]
      (is (= (concat (repeat 30 0) (repeat 10 9))
             (deref head 5000 ::timed-out))))))

(deftest test-to-base-validation
  (testing "x must be non-negative"
    (is (thrown-with-msg? clojure.lang.ExceptionInfo #"x must be non-negative"
                          (b/to-base -22/7 10)))
    (is (= {:x -1/4}
           (try (b/to-base -1/4 10)
                (catch clojure.lang.ExceptionInfo e (ex-data e))))))
  (testing "base must be an integer >= 2"
    (are [base] (thrown-with-msg? clojure.lang.ExceptionInfo #"base must be an integer >= 2"
                                  (b/to-base 1 base))
      1 0 -10 16M 2.5 nil)
    (is (= {:base 16M}
           (try (b/to-base 1 16M)
                (catch clojure.lang.ExceptionInfo e (ex-data e)))))))

(deftest test-to-base-input-types
  (testing "x may be an integer, ratio, decimal or float"
    (are [x] (= [[1] [4] []] (expansion x 16))
      5/4 1.25M 1.25 (float 1.25))
    (are [x] (= [[1 2] [] []] (expansion x 10))
      12 (int 12) (short 12) (byte 12) 12N (biginteger 12) 12.0M 12.0))
  (testing "base may be any integer type"
    (are [base] (= [[1] [4] []] (expansion 5/4 base))
      16 (int 16) 16N (biginteger 16))))

(deftest test-from-base
  (are [digits base expected] (= expected (b/from-base digits base))
    [[0] [] []]                  10   0
    [[1 5] [] []]                16   21
    [[1] [0 1] []]               2    5/4
    [[0] [1] [6]]                10   1/6
    [[3] [] [1 4 2 8 5 7]]       10   22/7
    [[0] [] [142 857]]           1000 1/7
    [[0] [0 0 7] [8 6 10 3 5 1]] 12   1/224)
  (testing "non-canonical digits still denote their value"
    (are [digits base expected] (= expected (b/from-base digits base))
      [[] [] []]      10 0
      [[0 0 1] [] []] 10 1
      [[0] [] [9]]    10 1
      [[0] [1 6] [6]] 10 1/6
      [[0] [] [3 3]]  10 1/3))
  (testing "base must be an integer >= 2"
    (is (thrown-with-msg? clojure.lang.ExceptionInfo #"base must be an integer >= 2"
                          (b/from-base [[1] [] []] 1)))))

(deftest test-to-base-seq-hand-verified
  (are [d base expected]
       (= expected (b/to-base-seq d base))

    1.25M 2  [[1] [0 1]]
    1.25M 4  [[1] [1]]
    1.25M 8  [[1] [2]]
    1.25M 10 [[1] [2 5]]
    1.25M 12 [[1] [3]]
    1.25M 16 [[1] [4]]))

;;
;; properties
;;

(defn- integer-oracle
  "Digits of integer q >= 0 by repeated division."
  [q base]
  (loop [q q, ds ()]
    (if (< q base)
      (vec (cons q ds))
      (recur (quot q base) (cons (rem q base) ds)))))

(defn- long-division-oracle
  "Brute-force expansion of x >= 0: long division that
  records each remainder and splits the digits where a
  remainder first repeats."
  [x base]
  (let [r (rationalize x)
        [n d] (if (ratio? r) [(numerator r) (denominator r)] [r 1])]
    (loop [r (rem n d), seen {}, ds []]
      (cond
        (zero? r)          [(integer-oracle (quot n d) base) ds []]
        (contains? seen r) [(integer-oracle (quot n d) base)
                            (subvec ds 0 (seen r))
                            (subvec ds (seen r))]
        :else              (let [y (*' r base)]
                             (recur (rem y d)
                                    (assoc seen r (count ds))
                                    (conj ds (quot y d))))))))

(def ^:private gen-ratio
  "Non-negative rationals with denominators up to 5000."
  (gen/let [n (gen/choose 0 1000000)
            d (gen/choose 1 5000)]
    (/ n d)))

(def ^:private gen-base
  "Small bases, large bases and bases beyond Long/MAX_VALUE."
  (gen/frequency [[6 (gen/choose 2 64)]
                  [3 (gen/choose 65 1000000)]
                  [1 (gen/fmap #(+' Long/MAX_VALUE %) (gen/choose 1 1000))]]))

(defspec test-to-base-matches-oracle 300
  (prop/for-all [x gen-ratio, base gen-base]
                (= (long-division-oracle x base) (expansion x base))))

(defspec test-from-base-inverts-to-base 300
  (prop/for-all [x gen-ratio, base gen-base]
                (= x (b/from-base (expansion x base) base))))

(defn- canonical?
  "Whether [i p r] is a canonical expansion in base: digits
  in range, no leading zeros, a repetend that is neither (0)
  nor (base - 1), and a minimal prefix and repetend."
  [[i p r] base]
  (let [lambda (count r)]
    (and (every? #(< -1 % base) (concat i p r))
         (or (= [0] i) (pos? (first i)))
         (not= [0] r)
         (not= [(dec' base)] r)
         (or (empty? p) (empty? r) (not= (last p) (last r)))
         (not-any? #(= r (take lambda (cycle (take % r))))
                   (filter #(zero? (rem lambda %)) (range 1 lambda))))))

(defspec test-to-base-is-canonical 300
  (prop/for-all [x gen-ratio, base gen-base]
                (canonical? (expansion x base) base)))

(defn- gcd [a b] (if (zero? b) a (recur b (rem a b))))

(defspec test-to-base-power-of-base-law 300
  ;; in base b^j the prefix shrinks to ceil(mu/j) digits and the
  ;; repetend to lambda/gcd(lambda, j): the order of b^j mod d2
  (prop/for-all [x gen-ratio, base (gen/choose 2 64), j (gen/choose 1 4)]
                (let [[_ p r] (expansion x base)
                      [_ p' r'] (expansion x (reduce *' (repeat j base)))
                      mu (count p)
                      lambda (count r)]
                  (= [(quot (+ mu j -1) j)
                      (if (zero? lambda) 0 (quot lambda (gcd lambda j)))]
                     [(count p') (count r')]))))
