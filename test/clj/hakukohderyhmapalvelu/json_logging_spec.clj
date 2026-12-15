(ns hakukohderyhmapalvelu.json-logging-spec
  (:require [cheshire.core :as json]
            [clojure.string :as string]
            [clojure.test :refer [deftest is testing]]
            [hakukohderyhmapalvelu.json-logging :as json-logging]
            [taoensso.timbre :as timbre])
  (:import (java.util Date)))

(defn- event [overrides]
  (merge {:level   :info
          :?ns-str "hakukohderyhmapalvelu.siirtotiedosto.ajastus.siirtotiedosto-app"
          :msg_    (delay "Ovara-hakukohderyhmapalvelu up")
          :instant (Date. 1765459701123)}
         overrides))

(defn- failing-step
  "Palauttaa poikkeuksen, jonka kutsupinossa on tämän nimiavaruuden funktio."
  []
  (try
    (throw (IllegalStateException. "kaatui"))
    (catch IllegalStateException e e)))

(defn- output->map [output]
  (json/parse-string output true))

(defn- log-lines
  "Ajaa funktion f niin, että Timbre kirjoittaa JSON-rivit palautettavaan listaan."
  [f]
  (let [lines (atom [])]
    (timbre/with-config (assoc timbre/example-config
                          :level :info
                          :output-fn json-logging/json-output-fn
                          :appenders {:capture {:enabled? true
                                                :fn       (fn [data] (swap! lines conj (force (:output_ data))))}})
      (f))
    @lines))

(deftest json-output-fn-test
  (testing "formats a log event as a single JSON line with the shared fields"
    (let [output (json-logging/json-output-fn (event {}))]
      (is (not (string/includes? output "\n")))
      (is (= {:time    "2025-12-11T13:28:21.123Z"
              :level   "INFO"
              :logger  "hakukohderyhmapalvelu.siirtotiedosto.ajastus.siirtotiedosto-app"
              :message "Ovara-hakukohderyhmapalvelu up"}
             (output->map output)))))

  (testing "writes logging context as root level fields"
    (let [result (output->map (json-logging/json-output-fn
                                (event {:context {:logMetricsOperation "OVARASIIRTOTIEDOSTOT"
                                                  "execution-id"       42
                                                  :other               {:a 1}
                                                  7                    "seven"
                                                  :marker              nil}})))]
      (is (= "OVARASIIRTOTIEDOSTOT" (:logMetricsOperation result)))
      (is (= 42 (:execution-id result)))
      (is (= "{:a 1}" (:other result)))
      (is (= "seven" (get result (keyword "7"))))
      (is (not (contains? result :marker)))))

  (testing "does not let logging context override the base fields"
    (let [result (output->map (json-logging/json-output-fn
                                (event {:context {:level "DEBUG" :message "overridden" :stack_trace "x"}})))]
      (is (= "INFO" (:level result)))
      (is (= "Ovara-hakukohderyhmapalvelu up" (:message result)))
      (is (nil? (:stack_trace result)))))

  (testing "writes the stack trace of an error as an array of lines"
    (let [error  (RuntimeException. "Surprising fail" (IllegalStateException. "root cause"))
          result (output->map (json-logging/json-output-fn
                                (event {:level :error :msg_ (delay "Operation failed") :?err error})))]
      (is (= "ERROR" (:level result)))
      (is (= "Operation failed" (:message result)))
      (is (= "java.lang.IllegalStateException: root cause" (first (:stack_trace result))))
      (is (some #(string/starts-with? % "at ") (:stack_trace result)))
      (is (not-any? #(re-find #"^\s" %) (:stack_trace result)))
      (is (some #(= "Wrapped by: java.lang.RuntimeException: Surprising fail" %)
                (:stack_trace result)))))

  (testing "writes Clojure frames with Clojure names and other frames as they are"
    (let [trace (:stack_trace (output->map (json-logging/json-output-fn
                                             (event {:level :error
                                                     :?err  (failing-step)}))))]
      (is (some #(re-find #"^at hakukohderyhmapalvelu\.json-logging-spec/failing-step \((.*/)?json_logging_spec\.clj:\d+\)$" %)
                trace))
      (is (not-any? #(string/includes? % "json_logging_spec$") trace))
      (is (some #(re-find #"^at (java|clojure\.lang)\.[\w.$]+\(\w+\.java:\d+\)$" %) trace))
      (is (= (dedupe trace) trace))))

  (testing "truncates a long stack trace so that the line stays under the 16 kB limit of a log event"
    (let [frames (into-array StackTraceElement
                             (map #(StackTraceElement. "some.long.package.name.SomeClass" (str "method" %) "SomeClass.java" %)
                                  (range 1000)))
          root   (doto (IllegalStateException. "root cause") (.setStackTrace frames))
          error  (doto (RuntimeException. "Surprising fail" root) (.setStackTrace frames))
          output (json-logging/json-output-fn (event {:level :error :msg_ (delay "Operation failed") :?err error}))
          result (output->map output)]
      (is (< (count (.getBytes ^String output "UTF-8")) 16000))
      (is (= "java.lang.IllegalStateException: root cause" (first (:stack_trace result))))
      (is (= "... (stack trace katkaistu)" (last (:stack_trace result))))))

  (testing "uses the error as the message when there is no message"
    (let [result (output->map (json-logging/json-output-fn
                                (event {:level :error :msg_ (delay "") :?err (RuntimeException. "Surprising fail")})))]
      (is (= "java.lang.RuntimeException: Surprising fail" (:message result))))))

(deftest logging-through-timbre-test
  (testing "writes the stack trace when an exception is logged as the first argument"
    (let [lines (log-lines #(timbre/error (RuntimeException. "Surprising fail") "Operation failed:" 42))]
      (is (= 1 (count lines)))
      (let [result (output->map (first lines))]
        (is (= "ERROR" (:level result)))
        (is (= "Operation failed: 42" (:message result)))
        (is (= "java.lang.RuntimeException: Surprising fail" (first (:stack_trace result))))
        (is (not (some #(= "... (stack trace katkaistu)" %) (:stack_trace result)))))))

  (testing "logs the completion of an operation with the operation in logMetricsOperation"
    (let [lines (log-lines #(json-logging/log-operation "OVARASIIRTOTIEDOSTOT"))]
      (is (= 1 (count lines)))
      (let [result (output->map (first lines))]
        (is (= "INFO" (:level result)))
        (is (= "Operaatio OVARASIIRTOTIEDOSTOT valmis" (:message result)))
        (is (= "OVARASIIRTOTIEDOSTOT" (:logMetricsOperation result))))))

  (testing "keeps the surrounding logging context on the completion line"
    (let [lines (log-lines #(timbre/with-context {:execution-id "abc"}
                              (json-logging/log-operation "OVARASIIRTOTIEDOSTOT")))
          result (output->map (first lines))]
      (is (= "abc" (:execution-id result)))
      (is (= "OVARASIIRTOTIEDOSTOT" (:logMetricsOperation result))))))
