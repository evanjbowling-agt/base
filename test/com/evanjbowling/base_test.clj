(ns com.evanjbowling.base-test
  (:require
   [clojure.test          :refer [deftest testing is are]]
   [com.evanjbowling.base :as b]))

(deftest test-to-base-integers
  (are [x base expected] (= expected (b/to-base x base))
    0       10 [[0] [] []]
    7       2  [[1 1 1] [] []]
    255     16 [[15 15] [] []]
    1000    10 [[1 0 0 0] [] []]
    1048576 2  [(cons 1 (repeat 20 0)) [] []]))

(deftest test-to-base-terminating
  (are [x base expected] (= expected (b/to-base x base))
    5/4      2  [[1] [0 1] []]
    1.25M    10 [[1] [2 5] []]
    1/8      4  [[0] [0 2] []]
    25.5M    16 [[1 9] [8] []]
    1.23456M 5  [[1] [1 0 4 1 3] []]
    1.23456M 10 [[1] [2 3 4 5 6] []]))

(deftest test-to-base-input-types
  (testing "x may be an integer, ratio, decimal or float"
    (are [x] (= [[1] [4] []] (b/to-base x 16))
      5/4 1.25M 1.25 (float 1.25))
    (are [x] (= [[1 2] [] []] (b/to-base x 10))
      12 (int 12) (short 12) (byte 12) 12N (biginteger 12) 12.0M 12.0))
  (testing "base may be any integer type"
    (are [base] (= [[1] [4] []] (b/to-base 5/4 base))
      16 (int 16) 16N (biginteger 16))))

(deftest test-to-base-seq-hand-verified
  (are [d base expected]
       (= expected (b/to-base-seq d base))

    1.25M 2  [[1] [0 1]]
    1.25M 4  [[1] [1]]
    1.25M 8  [[1] [2]]
    1.25M 10 [[1] [2 5]]
    1.25M 12 [[1] [3]]
    1.25M 16 [[1] [4]]))
