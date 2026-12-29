package com.citylogic.model.core;

public interface PolicyStrategy {
    void apply(City city);

    /** Nome leggibile mostrato nella UI e nelle notifiche. */
    default String getDisplayName() {
        return getClass().getSimpleName();
    }

    /** Descrizione sintetica degli effetti della policy. */
    default String getEffectDescription() {
        return "Nessun effetto aggiuntivo specificato.";
    }
}