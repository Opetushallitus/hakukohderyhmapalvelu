(ns hakukohderyhmapalvelu.timbre-config-spec
  (:require [cheshire.core :as json]
            [clojure.java.io :as io]
            [clojure.string :as string]
            [clojure.test :refer [deftest is testing]]
            [hakukohderyhmapalvelu.timbre-config :as timbre-config]
            [taoensso.timbre :as timbre])
  (:import (java.io File)
           (java.nio.file Files)
           (java.nio.file.attribute FileAttribute)))

(defn- log-file-lines
  "Palvelun lokitiedoston rivit. Tiedoston nimen lopussa voi olla isäntänimi (ympäristömuuttuja HOSTNAME)."
  [log-dir]
  (->> (.listFiles (io/file log-dir))
       (filter #(string/starts-with? (.getName ^File %) "app_hakukohderyhmapalvelu"))
       (mapcat #(string/split-lines (slurp %)))
       doall))

(defn- delete-recursively [path]
  (doseq [^File file (reverse (file-seq (io/file path)))]
    (.delete file)))

(deftest configure-logging-test
  (testing "the service writes its application log as JSON lines"
    (let [log-dir  (str (Files/createTempDirectory "hakukohderyhmapalvelu-logs" (make-array FileAttribute 0)))
          original timbre/*config*]
      (try
        (timbre-config/configure-logging! {:log {:base-path log-dir}})
        ; stdout-appender pois, jottei testiajon tuloste täyty lokiriveistä
        (timbre/merge-config! {:appenders {:println {:enabled? false}}})
        (timbre/error (RuntimeException. "kaatui") "Jotain meni vikaan")
        (timbre/info "Kaikki hyvin")
        (finally
          (timbre/set-config! original)))
      (let [lines        (try
                           (log-file-lines log-dir)
                           (finally
                             (delete-recursively log-dir)))
            [error info] (map #(json/parse-string % true) lines)]
        (is (= 2 (count lines)))
        (is (= "ERROR" (:level error)))
        (is (= "hakukohderyhmapalvelu.timbre-config-spec" (:logger error)))
        (is (= "Jotain meni vikaan" (:message error)))
        (is (= "java.lang.RuntimeException: kaatui" (first (:stack_trace error))))
        (is (= "INFO" (:level info)))
        (is (= "Kaikki hyvin" (:message info)))))))
