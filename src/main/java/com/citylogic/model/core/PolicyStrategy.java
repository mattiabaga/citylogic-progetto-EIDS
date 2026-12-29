package com.citylogic.model.core;

public interface PolicyStrategy {
    void apply(City city);

    /**
     * Applica gli effetti numerici della policy sulle metriche calcolate per il tick corrente.
     */
    default void applyToMetrics(CityState state) {
        // Nessuna modifica di default per compatibilità con strategie segnaposto o di test
    }

    /** Nome leggibile mostrato nella UI e nelle notifiche. */
    default String getDisplayName() {
        return getClass().getSimpleName();
    }

    /** Descrizione sintetica degli effetti della policy. */
    default String getEffectDescription() {
        return "Nessun effetto aggiuntivo specificato.";
    }
}