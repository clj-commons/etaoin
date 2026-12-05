(ns etaoin.unit.cleanup-test
  (:require
   [clojure.test :refer [deftest is testing]]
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

;; When cleanup throws after the body has thrown, the body's exception is the one
;; that explains what went wrong; the cleanup's is attached to it as suppressed.

(defn- thrown-by [f]
  (try (f) nil (catch Throwable t t)))

(defn- messages [^Throwable t]
  {:message    (ex-message t)
   :suppressed (mapv ex-message (.getSuppressed t))})

(defn- fail [msg]
  (fn [& _] (throw (ex-info msg {}))))

(deftest with-driver-keeps-the-body-exception-when-quit-fails
  (with-redefs [e/boot-driver (fn [& _] ::driver)
                e/quit        (fail "quit failed")]
    (is (= {:message "body failed" :suppressed ["quit failed"]}
           (messages (thrown-by #(e/with-driver :chrome _driver
                                   (throw (ex-info "body failed" {})))))))
    (testing "quit's exception still surfaces when the body returns"
      (is (= {:message "quit failed" :suppressed []}
             (messages (thrown-by #(e/with-driver :chrome _driver :ok))))))))

(deftest quit-keeps-the-disconnect-exception-when-stopping-fails
  (with-redefs [e/disconnect-driver (fail "delete session failed")
                e/stop-driver       (fail "stop failed")]
    (is (= {:message "delete session failed" :suppressed ["stop failed"]}
           (messages (thrown-by #(e/quit {:process ::process})))))))

(deftest with-frame-keeps-the-body-exception-when-switching-back-fails
  (with-redefs [e/switch-frame        (fn [& _])
                e/switch-frame-parent (fail "switch back failed")]
    (is (= {:message "body failed" :suppressed ["switch back failed"]}
           (messages (thrown-by #(e/with-frame ::driver :frame1
                                   (throw (ex-info "body failed" {})))))))))

(deftest with-script-timeout-keeps-the-body-exception-when-restoring-fails
  (let [sets (atom 0)]
    (with-redefs [e/get-script-timeout (constantly 30)
                  e/set-script-timeout (fn [& _]
                                         (when (= 2 (swap! sets inc))
                                           (throw (ex-info "restore failed" {}))))]
      (is (= {:message "body failed" :suppressed ["restore failed"]}
             (messages (thrown-by #(e/with-script-timeout ::driver 5
                                     (throw (ex-info "body failed" {}))))))))))

(deftest with-postmortem-keeps-the-body-exception-when-saving-fails
  (with-redefs [e/postmortem-handler (fail "screenshot failed")]
    (is (= {:message "body failed" :suppressed ["screenshot failed"]}
           (messages (thrown-by #(e/with-postmortem ::driver {}
                                   (throw (ex-info "body failed" {})))))))))
