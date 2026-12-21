(ns hakukohderyhmapalvelu.siirtotiedosto.ajastus.siirtotiedosto-app
  (:require [hakukohderyhmapalvelu.siirtotiedosto.siirtotiedosto-protocol :as siirtotiedosto]
            [clojure.tools.logging :as log]
            [com.stuartsierra.component :as component]
            [hakukohderyhmapalvelu.config :as c]
            [hakukohderyhmapalvelu.json-logging :as json-logging]
            [hakukohderyhmapalvelu.system :as system]
            [taoensso.timbre :as timbre])
  (:gen-class))


; Valmistumismerkinnän operaation nimi. Cloud-basen ovara-metrics-stack hälyttää, jos merkintää
; ei ole lokitettu määräajassa.
(def log-metrics-operation "OVARASIIRTOTIEDOSTOT")

(defn -main [& _]
  (json-logging/configure-json-logging!)
  (timbre/set-level! :info)
  ; Myös konfiguraation luku ja järjestelmän käynnistys (mm. migraatiot) ajetaan try-lohkossa, jotta
  ; niiden kaatuminen lokitetaan JSON-muotoisena virheenä.
  (try
    (let [config (c/make-config)
          _ (log/info "Ovara-hakukohderyhmapalvelu up, creating client and service")
          system (component/start-system (system/ovara-hakukohderyhmapalvelu-system config))
          s-service (:siirtotiedosto-service system)
          result (siirtotiedosto/create-next-siirtotiedostot s-service)]
      (log/info "Ready!" result)
      ; Lokitetaan valmistumismerkintä vain onnistuneesta operaatiosta, ei epäonnistuneesta tai kaatuneesta.
      (when (:success result)
        (json-logging/log-operation log-metrics-operation))
      (System/exit 0))
    (catch Throwable t
      ; Poikkeus ensimmäisenä argumenttina, jotta se tulkitaan virheeksi ja lokiriville tulee stack_trace.
      (log/error t "Siirtotiedosto operation failed unexpectedly:" (.getMessage t))
      (System/exit 1))))
