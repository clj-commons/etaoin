(ns etaoin.unit.locator-test
  (:require
   [clojure.test :refer [deftest is]]
   [etaoin.api :as e]
   [etaoin.query :as query]
   [etaoin.test-report]))

(deftest with-css-and-with-xpath-work-with-a-local-driver
  (let [driver {:type :chrome :locator query/locator-xpath}]
    (is (= query/locator-css (e/with-css driver (:locator driver))))
    (is (= query/locator-xpath (e/with-xpath driver (:locator driver))))
    (is (= query/locator-xpath (:locator driver)) "the local is left as it was")))

(def ^:dynamic *driver* nil)

(defn- current-locator [] (:locator *driver*))

(deftest with-css-rebinds-a-dynamic-var
  (binding [*driver* {:type :chrome :locator query/locator-xpath}]
    (is (= query/locator-css (e/with-css *driver* (current-locator)))
        "code called from the body sees the locator")
    (is (= query/locator-xpath (current-locator)))))
