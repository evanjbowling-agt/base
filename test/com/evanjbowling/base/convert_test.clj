(ns com.evanjbowling.base.convert-test
  (:require
   [clojure.test :refer [deftest testing is are]]
   [com.evanjbowling.base.convert :as c]))

(deftest test-integer-digits
  (are [n b expected]
       (= expected (c/integer-digits n b))
    0     2  [0]
    7     2  [1 1 1]
    32    2  [1 0 0 0 0 0]
    3     3  [1 0]
    2     3  [2]
    12345 10 [1 2 3 4 5]))

(deftest test-split-denominator
  (testing "mu is the max over primes p of gcd(d, b) of
  ceil(v_p(d) / v_p(b)); d2 is what shares nothing with b"
    (are [d b expected]
         (= expected (c/split-denominator d b))
      1    10 [0 1]
      7    10 [0 7]
      8    10 [3 1]
      12   10 [2 3]
      8    4  [2 1]
      224  12 [3 7]
      3125 10 [5 1]
      3125 2  [0 3125]))
  (testing "huge denominators split without factoring"
    (let [d (*' (.pow (biginteger 2) 4000) (.pow (biginteger 3) 2500) 7)]
      (is (= [4000 7] (c/split-denominator d 6))))))
