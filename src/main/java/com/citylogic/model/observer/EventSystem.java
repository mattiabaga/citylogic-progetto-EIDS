package com.citylogic.model.observer;

import com.citylogic.model.core.City;
import com.citylogic.model.core.EventCategory;
import com.citylogic.model.core.GameEvent;
import com.citylogic.model.core.PolicyStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Observer dedicato al rilevamento e alla notifica dei cambiamenti di Policy Urbane.
 */
public class EventSystem implements Observer {

    /** Rappresenta una notifica pronta per il feedback visivo al giocatore. */
    public record PolicyNotification(
            int tick,
            String message,
            String policyName,
            String effectDescription
    ) {}

    private List<GameEvent> processedEvents = List.of();
    private final List<PolicyNotification> policyNotifications = new ArrayList<>();
    private PolicyStrategy lastObservedPolicy;
    private Consumer<PolicyNotification> onPolicyNotification;

    /** Registra (o rimuove se null) il listener chiamato a ogni nuova notifica di policy. */
    public void setOnPolicyNotification(Consumer<PolicyNotification> listener) {
        this.onPolicyNotification = listener;
    }

    /** Restituisce una copia immutabile delle notifiche policy ricevute finora. */
    public List<PolicyNotification> getPolicyNotifications() {
        return List.copyOf(policyNotifications);
    }

    /** Restituisce l'ultima notifica policy emessa, oppure null se non ce ne sono. */
    public PolicyNotification getLastNotification() {
        return policyNotifications.isEmpty()
                ? null
                : policyNotifications.get(policyNotifications.size() - 1);
    }

    @Override
    public void update(City city) {
        if (city == null) {
            throw new IllegalArgumentException("City cannot be null");
        }

        List<GameEvent> currentEvents = city.getEvents();
        PolicyStrategy currentPolicy = city.getPolicyManager() != null
                ? city.getPolicyManager().getPolicy()
                : null;

        // Se lo storico è stato sostituito (es. caricamento salvataggio), riallinea senza toast falsi
        if (currentEvents.size() < processedEvents.size()
                || !currentEvents.subList(0, processedEvents.size()).equals(processedEvents)) {
            processedEvents = List.copyOf(currentEvents);
            lastObservedPolicy = currentPolicy;
            return;
        }

        if (currentEvents.size() == processedEvents.size()) {
            return;
        }

        List<GameEvent> newPolicyEvents = new ArrayList<>();
        for (int i = processedEvents.size(); i < currentEvents.size(); i++) {
            GameEvent event = currentEvents.get(i);
            if (event.category() == EventCategory.POLICY) {
                newPolicyEvents.add(event);
            }
        }

        processedEvents = List.copyOf(currentEvents);

        if (newPolicyEvents.isEmpty()) {
            return;
        }

        PolicyStrategy previousPolicy = lastObservedPolicy;
        lastObservedPolicy = currentPolicy;
        boolean singleBatch = (newPolicyEvents.size() == 1);

        List<PolicyNotification> generated = new ArrayList<>(newPolicyEvents.size());
        for (int i = 0; i < newPolicyEvents.size(); i++) {
            GameEvent event = newPolicyEvents.get(i);
            boolean isLatest = (i == newPolicyEvents.size() - 1);
            PolicyNotification notification = buildNotification(
                    event, previousPolicy, currentPolicy, isLatest, singleBatch);
            policyNotifications.add(notification);
            generated.add(notification);
        }

        if (onPolicyNotification != null) {
            for (PolicyNotification notification : generated) {
                onPolicyNotification.accept(notification);
            }
        }
    }

    private PolicyNotification buildNotification(GameEvent event,
                                                 PolicyStrategy previousPolicy,
                                                 PolicyStrategy currentPolicy,
                                                 boolean isLatest,
                                                 boolean singleBatch) {
        if (!isLatest || currentPolicy == null) {
            return new PolicyNotification(event.tick(), event.message(), "", "");
        }

        String displayName = currentPolicy.getDisplayName();
        String effect = currentPolicy.getEffectDescription();
        String message;

        if (!singleBatch) {
            message = event.message();
        } else if (previousPolicy == null) {
            message = "Policy attivata: " + displayName;
        } else if (previousPolicy.getClass() == currentPolicy.getClass()) {
            message = "Policy riapplicata: " + displayName;
        } else {
            message = "Policy modificata: " + previousPolicy.getDisplayName() + " → " + displayName;
        }

        return new PolicyNotification(event.tick(), message, displayName, effect);
    }
}