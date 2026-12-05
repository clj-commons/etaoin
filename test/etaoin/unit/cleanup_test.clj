(ns etaoin.unit.cleanup-test
  (:require
   [clojure.test :refer [deftest is]]
   [etaoin.api :as e]
   [etaoin.test-report])
  (:import [clojure.lang ExceptionInfo]))

(deftest with-frame-returns-to-the-parent-frame
  (let [calls (atom [])]
    (with-redefs [e/switch-frame        (fn [_driver q] (swap! calls conj [:frame q]))
                  e/switch-frame-parent (fn [_driver] (swap! calls conj [:parent]))]
      (is (= :result (e/with-frame ::driver :frame1 :result)))
      (is (= [[:frame :frame1] [:parent]] @calls))
      (reset! calls [])
      (is (thrown-with-msg? ExceptionInfo #"in the frame"
                            (e/with-frame ::driver :frame1
                              (throw (ex-info "in the frame" {})))))
      (is (= [[:frame :frame1] [:parent]] @calls)))))
