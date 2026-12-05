(ns etaoin.unit.xpath-test
  (:require [clojure.test :refer [deftest testing is]]
            [etaoin.test-report]
            [etaoin.impl.xpath :as xpath]))

(def xpath-samples
  [[{:tag :a} ".//a"]

   [{:tag :form :method :GET :class :message :index 5}
    ".//form[@method=\"GET\"][@class=\"message\"][5]"]

   [{:tag :button :fn/text "Press Me"} ".//button[text()=\"Press Me\"]"]

   [{:fn/has-text "download"} ".//*[contains(text(), \"download\")]"]

   [{:fn/has-string "download"} ".//*[contains(string(), \"download\")]"]

   [{:tag :div :fn/has-class "overlay"} ".//div[contains(@class, \"overlay\")]"]

   [{:fn/has-classes [:active :sticky :marked]}
    ".//*[contains(@class, \"active\")][contains(@class, \"sticky\")][contains(@class, \"marked\")]"]

   [{:tag :input :fn/disabled true} ".//input[@disabled=true()]"]

   [{:tag :input :fn/enabled false} ".//input[@disabled=true()]"]

   [{:tag :input :fn/disabled false} ".//input[@disabled=false()]"]

   [{:tag :input :fn/enabled true} ".//input[@disabled=false()]"]

   [{:tag :a :fn/link "yandex"} ".//a[contains(@href, \"yandex\")]"]

   [{:tag :p :fn/has-text "say \"hi\""} ".//p[contains(text(), 'say \"hi\"')]"]

   [{:tag :p :fn/text "it's"} ".//p[text()=\"it's\"]"]

   [{:tag :p :title "say \"hi\", it's"}
    ".//p[@title=concat('say \"hi\", it', \"'\", 's')]"]])

(deftest test-xpath-expand
  (doseq [[q xpath] xpath-samples]
    (testing (format "XPath %s" q)
      (is (= (xpath/expand q) xpath)))))

(deftest test-literal
  (is (= "\"plain\"" (xpath/literal "plain")))
  (is (= "'say \"hi\"'" (xpath/literal "say \"hi\"")))
  (is (= "\"it's\"" (xpath/literal "it's")))
  (is (= "concat('', \"'\", 'quoted', \"'\", ' \"both\"')" (xpath/literal "'quoted' \"both\"")))
  (is (= ".//text()[contains(., 'say \"hi\"')]/.." (xpath/node-by-text "say \"hi\""))))
