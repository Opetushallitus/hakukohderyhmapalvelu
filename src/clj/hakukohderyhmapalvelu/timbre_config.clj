(ns hakukohderyhmapalvelu.timbre-config
  (:require [taoensso.timbre :as timbre]
            [taoensso.timbre.appenders.core :refer [println-appender]]
            [taoensso.timbre.appenders.3rd-party.rolling :refer [rolling-appender]]
            [timbre-ns-pattern-level]
            [environ.core :refer [env]]
            [hakukohderyhmapalvelu.json-logging :as json-logging]))

(defn configure-logging!
  "Palvelun sovellusloki: stdout ja päivittäin vaihtuva lokitiedosto, josta loki viedään CloudWatchiin.
  Rivit kirjoitetaan JSON-muodossa (hakukohderyhmapalvelu.json-logging), yksi olio per rivi."
  [config]
  (timbre/merge-config!
    {:appenders
                     {:standard-out     {:enabled? false}
                      :println          (println-appender {:stream :std-out})
                      :rolling-appender (rolling-appender
                                          {:path    (str (-> config :log :base-path)
                                                         "/app_hakukohderyhmapalvelu"
                                                         (when (:hostname env) (str "_" (:hostname env))))
                                           :pattern :daily})}
     :middleware     [(timbre-ns-pattern-level/middleware {"com.zaxxer.hikari.HikariConfig" :debug
                                                           :all                             :info})]
     :output-fn      json-logging/json-output-fn}))
