(ns hakukohderyhmapalvelu.views.haun-asetukset-panel
  (:require [hakukohderyhmapalvelu.components.common.checkbox :as c]
            [hakukohderyhmapalvelu.components.common.radio :as r]
            [hakukohderyhmapalvelu.components.common.headings :as h]
            [hakukohderyhmapalvelu.components.common.input :as i]
            [hakukohderyhmapalvelu.components.common.label :as l]
            [hakukohderyhmapalvelu.components.common.link :as a]
            [hakukohderyhmapalvelu.components.common.panel :as p]
            [hakukohderyhmapalvelu.components.common.button :as button]
            [hakukohderyhmapalvelu.dates.datetime-local :as dl]
            [hakukohderyhmapalvelu.dates.date-parser :as d]
            [hakukohderyhmapalvelu.styles.styles-colors :as colors]
            [hakukohderyhmapalvelu.styles.layout-styles :as layout]
            [hakukohderyhmapalvelu.urls :as urls]
            [hakukohderyhmapalvelu.i18n.utils :as i18n-utils]
            [clojure.string :as string]
            [reagent.core :as reagent]
            [re-frame.core :as re-frame]
            [stylefy.core :as stylefy]
            [hakukohderyhmapalvelu.config :as conf]))

(def default-synthetic-application-form-key
  (:synthetic-application-form-key conf/config))

(def ^:private haun-asetukset-grid-styles
  {:display               "grid"
   :grid-template-columns "[haun-asetukset-label] 2fr [haun-asetukset-input] 4fr [end]"
   :grid-auto-rows        "minmax(min-content, max-content)"})

(defn- get-id-prefix [haun-asetus-key]
  (str (namespace haun-asetus-key)
       "-"
       (name haun-asetus-key)))

(def ^:private haun-asetukset-grid-item-layout-styles
  (merge
    (layout/flex-column-styles "flex-start" "center")
    {:padding-left   "20px"
     :padding-top    "5px"
     :padding-bottom "5px"
     :width          "450px"}))

(def ^:private haun-asetukset-haun-tiedot-styles
  {:border-left (str "1px solid " colors/gray-lighten-3)
   :padding     "20px"})

(def ^:private haun-asetukset-haun-tiedot-card-styles
  {:background-color      colors/gray-lighten-5
   :padding               "20px"
   :display               "grid"
   :grid-template-columns "[haun-tiedot-label] min-content 20px [haun-tiedot-data] 1fr [haun-tiedot-modify] min-content"})

(def ^:private haun-asetukset-haun-tiedot-label-styles
  {:grid-column-start "haun-tiedot-label"})

(def ^:private haun-asetukset-haun-tiedot-data-styles
  {:grid-column-start "haun-tiedot-data"})

(def ^:private haun-asetukset-haun-tiedot-hakuajat-styles
  {:list-style "none"
   :margin     "0"
   :padding    "0"})

(def ^:private haun-asetukset-haun-tiedot-modify-styles
  {:grid-column-start "haun-tiedot-modify"
   :grid-row-start    "1"
   :white-space       "nowrap"})

(def ^:private haun-asetukset-label-styles
  (merge
    haun-asetukset-grid-item-layout-styles
    {:border-left       (str "1px solid " colors/gray-lighten-3)
     :grid-column-start "haun-asetukset-label"
     :width "350px"}))

(def ^:private haun-asetukset-input-styles
  (merge
    haun-asetukset-grid-item-layout-styles
    {:grid-column-start "haun-asetukset-input"}))

(def ^:private haun-asetukset-required-legend-styles
  {:color       colors/gray-lighten-1
   :padding-top "1em"})

(def ^:private haun-asetukset-indented-styles
  (merge
   (layout/flex-column-styles "start" "start")
   {:margin-left "49px"}))

(defn- haun-asetukset-label-container [{:keys [component
                                               bold-left-label-margin?
                                               justify-content]}]
  [:div
   (cond-> (stylefy/use-style haun-asetukset-label-styles)
           bold-left-label-margin?
           (merge {:style {:border-left (str "2px solid " colors/blue-lighten-1)}})
           justify-content
           (merge {:style {:justify-content justify-content}}))
   component])

(defn- tallenna-haun-asetukset-label [{:keys [id
                                              label
                                              for]}]
  [:div
   (stylefy/use-style (-> haun-asetukset-label-styles
                          (dissoc :border-left)
                          (assoc :margin-top "30px")))
   [l/label
    (cond-> {:id    id
             :label label}
            for
            (assoc :for for))]])

(defn- haun-asetukset-label [{:keys [id
                                     label
                                     for
                                     required?
                                     bold-left-label-margin?
                                     justify-content]}]
  [haun-asetukset-label-container
   {:component               [l/label
                              (cond-> {:id    id
                                       :label (str label (when required? " *"))}
                                      for
                                      (assoc :for for))]
    :bold-left-label-margin? bold-left-label-margin?
    :justify-content         justify-content}])

(defn- haun-asetukset-input [{:keys [input-component]}]
  [:div
   (stylefy/use-style haun-asetukset-input-styles)
   input-component])

(defn- haun-asetukset-checkbox [{:keys [haku-oid
                                        haun-asetus-key
                                        type
                                        bold-left-label-margin?
                                        additional-disabled?
                                        on-change]}]
  (let [id-prefix   (get-id-prefix haun-asetus-key)
        checkbox-id (str id-prefix "-checkbox")
        label-id    (str id-prefix "-label")
        checked?    @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid haun-asetus-key])
        disabled?   @(re-frame/subscribe [:haun-asetukset/haun-asetukset-disabled? haku-oid])
        label       @(re-frame/subscribe [:translation haun-asetus-key])
        checkbox-fn (case type
                      :checkbox c/checkbox
                      :slider c/checkbox-slider)]
    [:<>
     [haun-asetukset-label
      {:id                      label-id
       :label                   label
       :bold-left-label-margin? bold-left-label-margin?}]
     [haun-asetukset-input
      {:input-component [checkbox-fn
                         {:id              checkbox-id
                          :checked?        checked?
                          :disabled?       (boolean (or disabled? additional-disabled?))
                          :on-change       (fn []
                                             (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                                                                 haku-oid
                                                                 haun-asetus-key
                                                                 (not checked?)])
                                             (when (some? on-change) (on-change (not checked?))))
                          :aria-labelledby label-id
                          :cypressid       checkbox-id}]}]]))

(defn- haun-asetukset-radio-button [{:keys [haku-oid
                                            haun-asetus-key
                                            label-key
                                            value
                                            on-change
                                            disabled?]}]
  (let [id-prefix      (get-id-prefix haun-asetus-key)
        radio-id       (str id-prefix "-radio-" value)
        selected-value @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid haun-asetus-key])
        label          @(re-frame/subscribe [:translation  label-key])]
    [:<>
     [haun-asetukset-input
      {:input-component [r/radio-with-label
                         {:id              radio-id
                          :name            (str haun-asetus-key)
                          :value           value
                          :checked?        (= value (str selected-value))
                          :disabled?       (boolean (or @(re-frame/subscribe [:haun-asetukset/haun-asetukset-disabled? haku-oid]) disabled?))
                          :label           (or label "<no translation>")
                          :on-change       (fn []
                                             (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                                                                 haku-oid
                                                                 haun-asetus-key
                                                                 (= "true" value)])
                                             (when (some? on-change) (on-change value)))
                          :cypressid       radio-id}]}]]))

(defn- hakukohteiden-maara-rajoitettu [{:keys [haku-oid]}]
  (let [checkbox-haun-asetus-key :haun-asetukset/hakukohteiden-maara-rajoitettu
        id-prefix                (get-id-prefix checkbox-haun-asetus-key)
        enabled?                 @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid checkbox-haun-asetus-key])
        text-input-id            (str id-prefix "-input")
        text-input-label-id      (str id-prefix "-input-label")
        text-input-label         @(re-frame/subscribe [:translation :haun-asetukset/hakukohteiden-enimmaismaara])
        disabled?                @(re-frame/subscribe [:haun-asetukset/haun-asetukset-disabled? haku-oid])
        value                    @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid :haun-asetukset/hakukohteiden-maara-rajoitus])]
    [:<>
     [haun-asetukset-checkbox
      {:haku-oid                haku-oid
       :haun-asetus-key         checkbox-haun-asetus-key
       :type                    :slider
       :bold-left-label-margin? enabled?}]
     (when enabled?
       [:<>
        [haun-asetukset-label
         {:id                      text-input-label-id
          :label                   text-input-label
          :required?               true
          :bold-left-label-margin? true}]
        [haun-asetukset-input
         {:input-component [i/input-number
                            (merge {:input-id   text-input-id
                                    :required?  true
                                    :on-change  (fn [value]
                                                  (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                                                                      haku-oid
                                                                      :haun-asetukset/hakukohteiden-maara-rajoitus
                                                                      value]))
                                    :aria-label text-input-label
                                    :min        1
                                    :disabled?  disabled?
                                    :cypressid  (str id-prefix "-input")}
                                   (when value
                                     {:value value}))]}]])]))

(defn- haun-asetukset-aikavali [{:keys [id-prefix value on-change required? disabled?]}]
  (let [orig-start (:start value)
        orig-end (:end value)
        datetime-local-supported? (dl/datetime-local-supported?)
        aikavali-picker-id (str id-prefix "-aikavali-picker")
        start-date-picker-id (str id-prefix "-start-date-picker")
        end-date-picker-id (str id-prefix "-end-date-picker")
        aikavali-describedby-id (str aikavali-picker-id "-describedby")
        aikavali-description @(re-frame/subscribe [:translation :haun-asetukset/aikavali])
        local-start-datetime (reagent/atom orig-start)
        local-end-datetime (reagent/atom orig-end)
        set-aikavali (fn set-aikavali [on-change start end]
                       (on-change {:start start
                                   :end   end}))]
      (if datetime-local-supported?
        [:div
         [:div
          [l/label
           {:id     aikavali-describedby-id
            :label  aikavali-description
            :hidden true}]
          [i/input-datetime-local
           (cond-> {:id        start-date-picker-id
                    :required? required?
                    :disabled? disabled?
                    :on-change (fn [value]
                                 (set-aikavali
                                   on-change
                                   (reset! local-start-datetime value)
                                   @local-end-datetime))}
                   @local-start-datetime
                   (assoc :value @local-start-datetime))]
          " - "
          [i/input-datetime-local
           (cond-> {:id        end-date-picker-id
                    :required? required?
                    :disabled? disabled?
                    :on-change (fn [value]
                                 (set-aikavali
                                   on-change
                                   @local-start-datetime
                                   (reset! local-end-datetime value)))}
                   @local-end-datetime
                   (assoc :value @local-end-datetime))]]]
        [:div @(re-frame/subscribe [:translation :yleiset/selain-ei-tue])])))

(defn- haun-asetukset-date-and-time [{:keys [id-prefix
                                             value]}]
  (let [get-date-value      (fn get-date-value [datetime-local-value]
                              (some-> datetime-local-value (subs 0 10)))
        get-time-value      (fn get-time-value [datetime-local-value]
                              (some-> datetime-local-value (subs 11)))
        date-picker-id      (str id-prefix "-date-picker")
        time-picker-id      (str id-prefix "-time-picker")
        date-describedby-id (str date-picker-id "-describedby")
        time-describedby-id (str time-picker-id "-describedby")
        date-describedby    @(re-frame/subscribe [:translation :haun-asetukset/syota-paivamaara])
        time-describedby    @(re-frame/subscribe [:translation :haun-asetukset/syota-kellonaika])
        prev-value-prop     (atom value)
        local-date-value    (reagent/atom (get-date-value value))
        local-time-value    (reagent/atom (get-time-value value))
        set-datetime-local  (fn set-datetime-local [on-change date-value time-value]
                              (cond (and (empty? date-value) (empty? time-value))
                                    (on-change "")
                                    (and (seq date-value) (seq time-value))
                                    (on-change (str date-value "T" time-value))))]
    (fn [{:keys [value on-change required? disabled? label-id]}]
      (when (not= value @prev-value-prop)
        (reset! prev-value-prop value)
        (reset! local-date-value (get-date-value value))
        (reset! local-time-value (get-time-value value)))
      [:div
       [l/label
        {:id     date-describedby-id
         :label  date-describedby
         :hidden true}]
       [i/input-date
        (cond-> {:id               date-picker-id
                 :required?        required?
                 :disabled?        disabled?
                 :on-change        (fn [value]
                                     (set-datetime-local
                                      on-change
                                      (reset! local-date-value value)
                                      @local-time-value))
                 :aria-describedby date-describedby-id
                 :aria-labelledby  label-id}
                @local-date-value
                (assoc :value @local-date-value))]
       [l/label
        {:id     time-describedby-id
         :label  time-describedby
         :hidden true}]
       [i/input-time
        (cond-> {:id               time-picker-id
                 :required?        required?
                 :disabled?        disabled?
                 :on-change        (fn [value]
                                     (set-datetime-local
                                      on-change
                                      @local-date-value
                                      (reset! local-time-value value)))
                 :aria-describedby time-describedby-id
                 :aria-labelledby  label-id}
                @local-time-value
                (assoc :value @local-time-value))]])))

(defn- haun-asetukset-date-time [{:keys [haku-oid
                                         haun-asetus-key
                                         required?
                                         bold-left-label-margin?]}]
  (let [id-prefix                 (get-id-prefix haun-asetus-key)
        label-id                  (str id-prefix "-label")
        date-time-picker-id       (str id-prefix "-date-time-picker")
        label                     @(re-frame/subscribe [:translation haun-asetus-key])
        datetime-local-supported? (dl/datetime-local-supported?)
        datetime-local-value      (some-> @(re-frame/subscribe
                                            [:haun-asetukset/haun-asetus haku-oid haun-asetus-key])
                                          d/date->iso-date-time-local-str)
        disabled?                 @(re-frame/subscribe [:haun-asetukset/haun-asetukset-disabled? haku-oid])]
    [:<>
     [haun-asetukset-label
      (cond-> {:id                      label-id
               :label                   label
               :required?               required?
               :bold-left-label-margin? bold-left-label-margin?}
              datetime-local-supported?
              (assoc :for date-time-picker-id))]
     [haun-asetukset-input
      {:input-component
       (if datetime-local-supported?
         [i/input-datetime-local
          (cond-> {:id        date-time-picker-id
                   :required? required?
                   :disabled? disabled?
                   :on-change (fn [value]
                                (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                                                    haku-oid
                                                    haun-asetus-key
                                                    value]))}
                  datetime-local-value
                  (assoc :value datetime-local-value))]
         [haun-asetukset-date-and-time
          (cond-> {:on-change (fn [value]
                                (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                                                    haku-oid
                                                    haun-asetus-key
                                                    value]))
                   :required? required?
                   :disabled? disabled?
                   :id-prefix id-prefix
                   :label-id  label-id}
                  datetime-local-value
                  (assoc :value datetime-local-value))])}]]))

(defn- haun-asetus-aikavali-container [{:keys [haku-oid required? haun-asetus-key]}]
  (let [id-prefix (get-id-prefix haun-asetus-key)
        label-id (str id-prefix "-label")
        input-id (str id-prefix "-input")
        label @(re-frame/subscribe [:translation haun-asetus-key])
        disabled? @(re-frame/subscribe [:haun-asetukset/haun-asetukset-disabled? haku-oid])
        orig-value @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid haun-asetus-key])
        parsed-orig-value {:start (some-> (get orig-value :start)
                                          d/long->date
                                          d/date->iso-date-time-local-str)
                           :end   (some-> (get orig-value :end)
                                          d/long->date
                                          d/date->iso-date-time-local-str)}]
    [:<>
     [haun-asetukset-label
      {:id    label-id
       :for   input-id
       :label label}]
     [haun-asetukset-input
      {:input-component [haun-asetukset-aikavali
                         {:on-change (fn [value]
                                       (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                                                           haku-oid
                                                           haun-asetus-key
                                                           value]))
                          :required? required?
                          :disabled? disabled?
                          :id-prefix id-prefix
                          :label-id  label-id
                          :value parsed-orig-value}]}]]))

(defn- liitteiden-takarajattomuus-sallittu? [haku]
  (let [kohdejoukko (first (string/split (or (:kohdejoukkoKoodiUri haku) "") #"#"))]
    (and (not (string/blank? kohdejoukko))
         (not= "haunkohdejoukko_12" kohdejoukko)
         (contains? #{"hakutapa_03" "hakutapa_04"}
                    (first (string/split (or (:hakutapaKoodiUri haku) "") #"#"))))))

(defn- liitteiden-muokkauksen-takaraja [{:keys [haku-oid takarajaton-sallittu?]} yhteishaku?]
  (let [id-prefix              (get-id-prefix :haun-asetukset/liitteiden-muokkauksen-takaraja)
        group-id               (str id-prefix "-group")
        label-id               (str id-prefix "-label")
        input-id               (str id-prefix "-input")
        group-label            @(re-frame/subscribe [:translation :haun-asetukset/liitteiden-muokkauksen-takaraja])
        input-label            @(re-frame/subscribe [:translation :haun-asetukset/liitteiden-muokkauksen-takaraja-vuorokausina])
        disabled?              @(re-frame/subscribe [:haun-asetukset/haun-asetukset-disabled? haku-oid])
        default-kellonaika     "15:00"
        default-paivaa         7
        ilman-takarajaa?
        @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid :haun-asetukset/liitteiden-muokkaus-ilman-takarajaa])
        hakemuskohtainen-raja-kaytossa?
        @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid :haun-asetukset/liitteiden-muokkauksen-hakemuskohtainen-takaraja-kaytossa])
        hakukohtainen-value    @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid :haun-asetukset/liitteiden-muokkauksen-takaraja])
        hakukohtainen-kellonaika-value
        @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid :haun-asetukset/liitteiden-muokkauksen-hakukohtainen-takaraja-kellonaika])
        hakemuskohtainen-value @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid :haun-asetukset/liitteiden-muokkauksen-hakemuskohtainen-takaraja-paivaa])
        hakemuskohtainen-kellonaika-value
        @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid :haun-asetukset/liitteiden-muokkauksen-hakemuskohtainen-takaraja-kellonaika])]
    [:<>
     [haun-asetukset-label
      {:id                      label-id
       :bold-left-label-margin? (not yhteishaku?)
       :required?               true
       :label                   group-label
       :justify-content         "start"}]
     [:div
      (stylefy/use-style {:margin-bottom "16px"}
                         {:role            "radiogroup"
                          :id              group-id
                          :aria-labelledby label-id})
      (when takarajaton-sallittu?
        [haun-asetukset-input
         {:input-component
          [r/radio-with-label
          {:id          (str id-prefix "-radio-ei-takarajaa")
           :name        (str :haun-asetukset/liitteiden-muokkauksen-hakemuskohtainen-takaraja-kaytossa)
           :value       "ei-takarajaa"
           :checked?    (true? ilman-takarajaa?)
           :disabled?   (boolean disabled?)
           :label       @(re-frame/subscribe [:translation :haun-asetukset/liitteiden-muokkauksen-takaraja-ei-kaytossa])
           :on-change   #(re-frame/dispatch [:haun-asetukset/set-haun-asetus
                                             haku-oid :haun-asetukset/liitteiden-muokkaus-ilman-takarajaa true])
           :cypressid   (str id-prefix "-radio-ei-takarajaa")}]}])
      [haun-asetukset-radio-button
       {:haku-oid        haku-oid
        :label-key       :haun-asetukset/liitteiden-muokkauksen-takaraja-hakukohtainen
        :haun-asetus-key :haun-asetukset/liitteiden-muokkauksen-hakemuskohtainen-takaraja-kaytossa
        :value           "false"}]
      (when (false? hakemuskohtainen-raja-kaytossa?)
        (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                            haku-oid
                            :haun-asetukset/liitteiden-muokkauksen-takaraja
                            (str (or hakukohtainen-value default-paivaa))])
        (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                            haku-oid
                            :haun-asetukset/liitteiden-muokkauksen-hakukohtainen-takaraja-kellonaika
                            (or hakukohtainen-kellonaika-value default-kellonaika)])
        [:div
         (stylefy/use-style haun-asetukset-indented-styles)
         [l/label
          {:for   input-id
           :label (or input-label "<translation missing>")}]
         [:div
          (stylefy/use-style (merge layout/vertical-align-center-styles
                                    {:margin-bottom "8px"}))
          [i/input-number
           {:input-id  input-id
            :required? false
            :on-change (fn [value]
                         (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                                             haku-oid
                                             :haun-asetukset/liitteiden-muokkauksen-takaraja
                                             value]))
            :min       0
            :disabled? disabled?
            :cypressid input-id
            :value     (str (or hakukohtainen-value default-paivaa))}
           {:max-width    "160px"
            :margin-right "8px"}]
          [i/input-time
           {:id        "time"
            :required? false
            :disabled? disabled?
            :on-change (fn [value]
                         (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                                             haku-oid
                                             :haun-asetukset/liitteiden-muokkauksen-hakukohtainen-takaraja-kellonaika
                                             value]))
            :value     (or hakukohtainen-kellonaika-value default-kellonaika)}]]])
      [haun-asetukset-radio-button
       {:haku-oid        haku-oid
        :disabled?       yhteishaku?
        :label-key       :haun-asetukset/liitteiden-muokkauksen-takaraja-hakemuskohtainen
        :haun-asetus-key :haun-asetukset/liitteiden-muokkauksen-hakemuskohtainen-takaraja-kaytossa
        :value           "true"}]
      (when (true? hakemuskohtainen-raja-kaytossa?)
        (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                            haku-oid
                            :haun-asetukset/liitteiden-muokkauksen-hakemuskohtainen-takaraja-paivaa
                            (str (or hakemuskohtainen-value default-paivaa))])
        (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                            haku-oid
                            :haun-asetukset/liitteiden-muokkauksen-hakemuskohtainen-takaraja-kellonaika
                            (or hakemuskohtainen-kellonaika-value default-kellonaika)])
        [:div
         (stylefy/use-style haun-asetukset-indented-styles)
         [l/label
          {:for   input-id
           :label input-label}]
         [:div
          (stylefy/use-style layout/vertical-align-center-styles)
          [i/input-number
           {:input-id  input-id
            :required? false
            :on-change (fn [value]
                         (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                                             haku-oid
                                             :haun-asetukset/liitteiden-muokkauksen-hakemuskohtainen-takaraja-paivaa
                                             value]))
            :min       0
            :disabled? disabled?
            :cypressid input-id
            :value     (str (or hakemuskohtainen-value default-paivaa))}
           {:max-width    "160px"
            :margin-right "8px"}]
          [i/input-time
           {:id        "time"
            :required? false
            :disabled? disabled?
            :on-change (fn [value]
                         (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                                             haku-oid
                                             :haun-asetukset/liitteiden-muokkauksen-hakemuskohtainen-takaraja-kellonaika
                                             value]))
            :value     (or hakemuskohtainen-kellonaika-value default-kellonaika)}]]])]]))

(defn- hakijakohtainen-paikan-vastaanottoaika [{:keys [haku-oid]}]
  (let [id-prefix (get-id-prefix :haun-asetukset/hakijakohtainen-paikan-vastaanottoaika)
        label-id  (str id-prefix "-label")
        input-id  (str id-prefix "-input")
        label     @(re-frame/subscribe [:translation :haun-asetukset/hakijakohtainen-paikan-vastaanottoaika])
        disabled? @(re-frame/subscribe [:haun-asetukset/haun-asetukset-disabled? haku-oid])
        value     @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid :haun-asetukset/hakijakohtainen-paikan-vastaanottoaika])]
    [:<>
     [haun-asetukset-label
      {:id    label-id
       :for   input-id
       :label label}]
     [haun-asetukset-input
      {:input-component [i/input-number
                         (merge {:input-id  input-id
                                 :required? false
                                 :on-change (fn [value]
                                              (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                                                                  haku-oid
                                                                  :haun-asetukset/hakijakohtainen-paikan-vastaanottoaika
                                                                  value]))
                                 :min       0
                                 :disabled? disabled?
                                 :cypressid input-id}
                                (when value
                                  {:value value}))]}]]))

(defn- synteettisen-hakemuksen-lomakeavain [{:keys [haku-oid]}]
  (let [id-prefix (get-id-prefix :haun-asetukset/synteettisen-hakemuksen-lomakeavain)
        label-id  (str id-prefix "-label")
        input-id  (str id-prefix "-input")
        label     @(re-frame/subscribe [:translation :haun-asetukset/synteettisen-hakemuksen-lomakeavain])
        value     (re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid :haun-asetukset/synteettisen-hakemuksen-lomakeavain])]
    [:<>
     [haun-asetukset-label
      {:id    label-id
       :for   input-id
       :label label}]
     [haun-asetukset-input
      {:input-component [i/input-text
                         (merge {:input-id  input-id
                                 :placeholder ""
                                 :aria-label ""
                                 :on-change (fn [value]
                                              (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                                                                  haku-oid
                                                                  :haun-asetukset/synteettisen-hakemuksen-lomakeavain
                                                                  value]))
                                 :is-disabled true
                                 :cypressid input-id}
                                (when value
                                  {:value value}))]}]]))

(defn- synteettiset-hakemukset [{:keys [haku-oid]}]
  (let [disabled? @(re-frame/subscribe [:haun-asetukset/synteettiset-hakemukset-disabled? haku-oid])]
    [haun-asetukset-checkbox
     {:haku-oid                haku-oid
      :haun-asetus-key         :haun-asetukset/synteettiset-hakemukset
      :type                    :slider
      :additional-disabled?    disabled?
      :on-change               (fn [checked?]
                                 (re-frame/dispatch [:haun-asetukset/set-haun-asetus
                                                     haku-oid
                                                     :haun-asetukset/synteettisen-hakemuksen-lomakeavain
                                                     (if checked?
                                                       default-synthetic-application-form-key
                                                       nil)]))
      :bold-left-label-margin? false}]))

(defn- haun-asetukset-sijoittelu [{:keys [haku-oid]}]
  (let [sijoittelu? @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid :haun-asetukset/sijoittelu])]
    [:<>
     [haun-asetukset-checkbox
      {:haku-oid                haku-oid
       :haun-asetus-key         :haun-asetukset/sijoittelu
       :type                    :checkbox
       :bold-left-label-margin? sijoittelu?}]
     [haun-asetukset-date-time
      {:haku-oid                haku-oid
       :haun-asetus-key         :haun-asetukset/valintatulokset-valmiina-viimeistaan
       :required?               sijoittelu?
       :bold-left-label-margin? true}]
     [haun-asetukset-date-time
      {:haku-oid                haku-oid
       :haun-asetus-key         :haun-asetukset/varasijasaannot-astuvat-voimaan
       :required?               sijoittelu?
       :bold-left-label-margin? true}]
     [haun-asetukset-date-time
      {:haku-oid                haku-oid
       :haun-asetus-key         :haun-asetukset/varasijataytto-paattyy
       :required?               false
       :bold-left-label-margin? true}]]))

(defn- hakuajat [haku-oid hakuajat-label-id]
  (let [hakuajat @(re-frame/subscribe [:haun-asetukset/hakuajat haku-oid])]
    [:div
     (stylefy/use-style haun-asetukset-haun-tiedot-data-styles)
     (into [:ol
            (let [cypressid (str "hakuajat-" haku-oid)]
              (merge (stylefy/use-style haun-asetukset-haun-tiedot-hakuajat-styles)
                     {:aria-labelledby hakuajat-label-id
                      :cypressid       cypressid}))]
           (map (fn [hakuaika]
                  [:li
                   (:alkaa hakuaika) " - " (:paattyy hakuaika)])
                hakuajat))]))

(defn- haun-tiedot [haku-oid haku-name-id]
  (let [form               @(re-frame/subscribe [:haun-asetukset/form haku-oid])
        lang               @(re-frame/subscribe [:lang])
        hakuajat-label-id  (str "haun-asetukset-" haku-oid "-hakuajat-label")
        form-name-label-id (str "haun-asetukset-" haku-oid "-form-name-label")
        form-name-id       (str "haun-asetukset-" haku-oid "-form-name")]
    [:div
     (stylefy/use-style haun-asetukset-haun-tiedot-styles)
     [:div
      (stylefy/use-style haun-asetukset-haun-tiedot-card-styles)
      [:div
       (stylefy/use-style haun-asetukset-haun-tiedot-label-styles)
       [:span
        {:id hakuajat-label-id}
        @(re-frame/subscribe [:translation :yleiset/hakuajat])]]
      [hakuajat haku-oid hakuajat-label-id]
      [:div
       (stylefy/use-style haun-asetukset-haun-tiedot-label-styles)
       [:span
        {:id form-name-label-id}
        @(re-frame/subscribe [:translation :yleiset/hakulomake])]]
      [:div
       (stylefy/use-style haun-asetukset-haun-tiedot-data-styles)
       (when form
         [:<>
          [:span
           {:id              form-name-id
            :aria-labelledby form-name-label-id}
           (i18n-utils/get-with-fallback (:name form) lang)
           " "]
          [a/link
           {:href             (urls/get-url :lomake-editori.editor (:key form))
            :target           "_blank"
            :label            @(re-frame/subscribe [:translation :yleiset/muokkaa-lomaketta])
            :aria-describedby form-name-id}]])]
      [:div
       (stylefy/use-style haun-asetukset-haun-tiedot-modify-styles)
       [a/link
        {:href             (urls/get-url :kouta.haku haku-oid)
         :target           "_blank"
         :label            @(re-frame/subscribe [:translation :yleiset/muokkaa-hakua])
         :aria-describedby haku-name-id}]]]]))

(defn- haun-asetukset []
  (let [haku-oid  @(re-frame/subscribe [:haun-asetukset/selected-haku-oid])
        haku      @(re-frame/subscribe [:haun-asetukset/haku haku-oid])
        takarajaton-sallittu? (liitteiden-takarajattomuus-sallittu? haku)
        lang      @(re-frame/subscribe [:lang])
        toinen-aste-yhteishaku? @(re-frame/subscribe [:haun-asetukset/toinen_aste_yhteishaku? haku-oid])
        kk? @(re-frame/subscribe [:haun-asetukset/kk? haku-oid])
        save-status @(re-frame/subscribe [:haun-asetukset/save-status])
        save-errors (take-last 5 (:errors save-status))
        changes-saved? (:changes-saved save-status)
        all-required-filled? (and (or (not @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid :haun-asetukset/hakukohteiden-maara-rajoitettu]))
                                      (not (nil? @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid :haun-asetukset/hakukohteiden-maara-rajoitus]))))
                                  (not (nil? @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid :haun-asetukset/hakukierros-paattyy])))
                                  (or (some? @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid :haun-asetukset/liitteiden-muokkauksen-hakemuskohtainen-takaraja-kaytossa]))
                                       (and takarajaton-sallittu?
                                            (true? @(re-frame/subscribe [:haun-asetukset/haun-asetus haku-oid :haun-asetukset/liitteiden-muokkaus-ilman-takarajaa])))))
        id-prefix (str "haun-asetukset-" haku-oid)
        header-id (str id-prefix "-header")
        haku-name (i18n-utils/get-with-fallback (:nimi haku) lang)
        jatkuva-haku? (string/starts-with? (or (:hakutapaKoodiUri haku) "") 
                                           "hakutapa_03")
        yhteishaku? (string/starts-with? (or (:hakutapaKoodiUri haku) "")
                                         "hakutapa_01")]
    [:section
     [:header
      [h/heading
       {:cypressid header-id
        :level     :h3
        :id        header-id}
       (str haku-name)]]
     [haun-tiedot haku-oid header-id]
     [:div
      (stylefy/use-style
        haun-asetukset-grid-styles
        {:role            "form"
         :aria-labelledby header-id})
      [hakukohteiden-maara-rajoitettu
       {:haku-oid haku-oid}]
      [haun-asetukset-checkbox
       {:haku-oid                haku-oid
        :haun-asetus-key         :haun-asetukset/jarjestetyt-hakutoiveet
        :type                    :slider
        :bold-left-label-margin? false}]
      [haun-asetukset-checkbox
       {:haku-oid                haku-oid
        :haun-asetus-key         :haun-asetukset/useita-hakemuksia
        :type                    :slider
        :bold-left-label-margin? false}]
      (when kk?
        [synteettiset-hakemukset
         {:haku-oid haku-oid}])
      (when kk?
        [synteettisen-hakemuksen-lomakeavain
         {:haku-oid haku-oid}])
      [hakijakohtainen-paikan-vastaanottoaika
       {:haku-oid haku-oid}]
      [haun-asetukset-date-time
       {:haku-oid                haku-oid
        :haun-asetus-key         :haun-asetukset/paikan-vastaanotto-paattyy
        :required?               false
        :bold-left-label-margin? false}]
      [haun-asetukset-date-time
       {:haku-oid                haku-oid
        :haun-asetus-key         :haun-asetukset/hakukierros-paattyy
        :required?               true
        :bold-left-label-margin? false}]
      [haun-asetukset-sijoittelu
       {:haku-oid haku-oid}]
      [liitteiden-muokkauksen-takaraja
       {:haku-oid haku-oid
        :takarajaton-sallittu? takarajaton-sallittu?} yhteishaku?]
      [haun-asetus-aikavali-container
       {:haku-oid         haku-oid
        :required?        false
        :haun-asetus-key  :haun-asetukset/valintatulosten-julkaiseminen-hakijoille}]
      (when kk?
        [haun-asetukset-date-time
         {:haku-oid                haku-oid
          :haun-asetus-key         :haun-asetukset/ilmoittautuminen-paattyy
          :required?               false
          :bold-left-label-margin? false}])
      (when kk?
        [haun-asetukset-date-time
         {:haku-oid                haku-oid
          :haun-asetus-key         :haun-asetukset/automaattinen-hakukelpoisuus-paattyy
          :required?               false
          :bold-left-label-margin? false}])
      (when toinen-aste-yhteishaku?
        [haun-asetukset-date-time
         {:haku-oid                haku-oid
          :haun-asetus-key         :haun-asetukset/harkinnanvaraisen-valinnan-paatosten-tallennus-paattyy
          :required?               false
          :bold-left-label-margin? false}])
      (when toinen-aste-yhteishaku?
        [haun-asetus-aikavali-container
         {:haku-oid                haku-oid
          :required?               false
          :haun-asetus-key         :haun-asetukset/oppilaitosten-virkailijoiden-valintapalvelun-kaytto-estetty}])
      (when (or toinen-aste-yhteishaku? jatkuva-haku?)
        [haun-asetukset-date-time
         {:haku-oid                haku-oid
          :haun-asetus-key         :haun-asetukset/valintaesityksen-hyvaksyminen
          :required?               false
          :bold-left-label-margin? false}])
      (when toinen-aste-yhteishaku?
        [haun-asetukset-date-time
         {:haku-oid                haku-oid
          :haun-asetus-key         :haun-asetukset/koetulosten-tallentaminen
          :required?               false
          :bold-left-label-margin? false}])
      (when toinen-aste-yhteishaku?
        [haun-asetukset-date-time
         {:haku-oid                haku-oid
          :haun-asetus-key         :haun-asetukset/suoritusten-vahvistuspaiva
          :required?               true
          :bold-left-label-margin? false}])
      (when toinen-aste-yhteishaku?
        [haun-asetukset-date-time
         {:haku-oid                haku-oid
          :haun-asetus-key         :haun-asetukset/valintalaskentapaiva
          :required?               true
          :bold-left-label-margin? false}])
      [tallenna-haun-asetukset-label
       {:id                      "id"
        :label                   (cond
                                   (not all-required-filled?) @(re-frame/subscribe [:translation :haun-asetukset/tayta-pakolliset])
                                   (not changes-saved?) @(re-frame/subscribe [:translation :haun-asetukset/muutoksia-ei-viela-tallennettu])
                                   :else "")
        :required?               false}]
      [:div
       [haun-asetukset-input
        {:input-component
         [button/button {:cypressid    "save-ohjausparametrit"
                         :disabled?    (or changes-saved?
                                           (not all-required-filled?))
                         :label        @(re-frame/subscribe [:translation :haun-asetukset/tallenna])
                         :on-click     #(re-frame/dispatch [:haun-asetukset/save-ohjausparametrit
                                                            haku-oid])
                         :style-prefix "save-ohjausparametrit-btn"
                         :custom-style {:is-danger  false
                                        :float      "right"
                                        :display    "block"
                                        :font-size  "16px"
                                        :margin-top "30px"}}]}]]]
     (when (not-empty save-errors)
       [:div
        (map (fn [error]
               [:div [l/label
                      {:id    "error-info"
                       :label (:message error)}
                      {:color "red"}]])
             save-errors)])
     [:div
      (stylefy/use-style
        haun-asetukset-required-legend-styles)
      @(re-frame/subscribe [:translation :yleiset/pakolliset-kentat])]]))

(defn haun-asetukset-panel []
  [p/panel
   {}
   @(re-frame/subscribe [:translation :haun-asetukset/haun-asetukset])
   [haun-asetukset]])

