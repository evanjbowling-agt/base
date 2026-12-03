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

(deftest test-to-base-seq-hand-verified
  (are [d base expected]
       (= expected (b/to-base-seq d base))

    1.25M 2  [[1] [0 1]]
    1.25M 4  [[1] [1]]
    1.25M 8  [[1] [2]]
    1.25M 10 [[1] [2 5]]
    1.25M 12 [[1] [3]]
    1.25M 16 [[1] [4]]))
