(ns etaoin.ide-test
  (:require
   [clojure.edn :as edn]
   [clojure.java.io :as io]
   [clojure.test :refer [deftest use-fixtures]]
   [etaoin.api :as e]
   [etaoin.api-test :as api-test]
   [etaoin.ide.flow :as ide]
   [etaoin.test-report :as test-report]))

(def ^:dynamic *driver* nil)
(def ^:dynamic *base-url* nil)
(def ^:dynamic *test-file-path* nil)

(defn get-default-drivers
  "Default drivers for ide tests"
  []
  [:firefox :chrome])

(defn get-supported-drivers
  "Drivers that can run ide tests when requested"
  []
  [:firefox :chrome :safari])

(defn get-drivers-from-env []
  (when-let [override (System/getenv "ETAOIN_IDE_TEST_DRIVERS")]
    (->> override
         edn/read-string
         ;; ignore drivers we can't support for these tests
         (filter #(some #{%} (get-supported-drivers))))))

(def drivers
  (or (get-drivers-from-env)
      (get-default-drivers)))

(defn fixture-browser [f]
  (let [base-url       (api-test/test-server-url "")
        test-file-path (-> "ide/test.side" io/resource str)]
    (doseq [type drivers]
      (e/with-driver type driver
        (e/go driver base-url)
        (binding [*driver*         driver
                  *base-url*       base-url
                  *test-file-path* test-file-path
                  test-report/*context* (name type)]
          (f))))))

(use-fixtures
  :each
  fixture-browser)

(defn report-browsers [f]
  (println "Testing with browsers:" drivers)
  (f))

(use-fixtures
  :once
  report-browsers
  api-test/test-server)

(deftest test-asserts
  ;; safaridriver's Get Element Text returns the element's textContent, source whitespace
  ;; included, instead of its rendered text, so assertText on #find-quote fails.
  ;; Witnessed on Safari 27.2 on 2026-12-05, see also SeleniumHQ/selenium#10735.
  (e/when-not-safari *driver*
    (ide/run-ide-script *driver* *test-file-path*
                        {:base-url *base-url* :test-name "test-asserts"})))

(deftest test-click-type-select
  (ide/run-ide-script *driver* *test-file-path*
                      {:base-url *base-url* :test-name "test-click-type-select"}))

(deftest test-drag-n-drop
  (ide/run-ide-script *driver* *test-file-path*
                      {:base-url *base-url* :test-name "test-drag-n-drop"}))

(deftest test-select-window
  (ide/run-ide-script *driver* *test-file-path*
                      {:base-url *base-url* :test-name "test-select-window"}))

(deftest test-send-keys
  ;; In Element Send Keys, safaridriver releases an explicit Shift before the next lowercase
  ;; letter, as the spec's text says; chromedriver and geckodriver keep it held, which is what
  ;; this test expects. See w3c/webdriver#1322.
  (e/when-not-safari *driver*
    (ide/run-ide-script *driver* *test-file-path*
                        {:base-url *base-url* :test-name "test-send-keys"})))

(deftest test-control-flow
  (ide/run-ide-script *driver* *test-file-path*
                      {:base-url *base-url* :test-name "test-control-flow"}))

(deftest test-wait-for
  (ide/run-ide-script *driver* *test-file-path*
                      {:base-url *base-url* :test-name "test-wait-for"}))
