# Architettura Policy Engine

## Scopo
Gestire attivazione, cambio e disattivazione delle Policy Urbane durante la simulazione, garantendo che:
- si possa cambiare policy a partita in corso senza ricreare `City` o `TickEngine` (AC 1);
- ogni policy modifichi le metriche a ogni tick in modo diverso dalle altre (AC 2);
- ci sia al massimo una policy attiva per volta (AC 3).

## Struttura e classi principali
Il modulo usa il pattern **Strategy**:
- `PolicyStrategy` (interfaccia in `model.core`): definisce il contratto comune con `apply(City)`, `applyToMetrics(CityState)` (metodo `default` per gli effetti al tick), `getDisplayName()` e `getEffectDescription()`.
- `PolicyManager` (in `model.core`): mantiene l'unico riferimento `currentPolicy` (garantendo l'esclusività) ed espone `setPolicy`, `getPolicy`, `hasActivePolicy`, `clearPolicy` e `applyPolicy`.
- Policy concrete (in `model.core.policies`):
  - `GreenPolicy`: inquinamento -20%, felicità +5, ricavi positivi -10%
  - `IndustrialExpansionPolicy`: inquinamento +25%, felicità -5, ricavi positivi +25%
  - `TaxPolicy`: ricavi positivi +20%, felicità -8
  - `EnvironmentalRegulationPolicy`: inquinamento -35%, felicità +3, ricavi positivi -15%
  - `IncentivesPolicy`: felicità +8, ricavi positivi -12%

I valori sono salvati come costanti nelle singole classi. La felicità resta sempre tra 0 e 100, l'inquinamento non scende sotto 0 e i moltiplicatori sul reddito si applicano solo se `income > 0` (per evitare problemi con città vuote o in passivo).

## Integrazione con il resto del sistema
- **Controller e modello:** `GameViewController` passa le scelte utente a `GameController` (`setPolicy`, `deactivatePolicy`), che delega a `City`. `City` aggiorna `PolicyManager`, registra l'evento `EventCategory.POLICY` nel `GameLog` e notifica gli Observer.
- **Simulazione:** in `TickEngine.tick()`, dopo i calcoli base di popolazione, felicità, inquinamento e ricavi, la policy attiva viene applicata su una copia temporanea di `CityState` (modificando solo `happiness`, `pollution` e `income`) prima di `city.applyTickResults(...)`. Così se qualcosa fallisce lo stato della città resta invariato.
- **Notifiche UI:** `EventSystem` (Observer) legge i nuovi eventi `POLICY` dal `GameLog` e genera una `PolicyNotification` che `GameViewController` mostra come banner temporaneo. I calcolatori base e il `TickEngine` non dipendono mai dalle classi concrete delle policy, quindi aggiungerne una nuova non richiede di toccare il motore.

## Diagramma delle classi

```plantuml
@startuml
class GameController {
  + setPolicy(p : PolicyStrategy)
  + deactivatePolicy()
  + nextTick()
}

class City {
  + setPolicy(p : PolicyStrategy)
  + deactivatePolicy()
  + getPolicyManager() : PolicyManager
}

class PolicyManager {
  - currentPolicy : PolicyStrategy
  + setPolicy(p : PolicyStrategy)
  + clearPolicy()
  + applyPolicy(state : CityState)
}

interface PolicyStrategy {
  + apply(city : City)
  + applyToMetrics(state : CityState)
  + getDisplayName() : String
  + getEffectDescription() : String
}

class TickEngine {
  + tick()
}

class EventSystem
class GameViewController

GameController --> City
GameController --> TickEngine
City *-- PolicyManager
PolicyManager o-- "0..1" PolicyStrategy
TickEngine --> City
TickEngine ..> PolicyManager
GameViewController --> GameController
GameViewController *-- EventSystem

GreenPolicy ..|> PolicyStrategy
IndustrialExpansionPolicy ..|> PolicyStrategy
TaxPolicy ..|> PolicyStrategy
EnvironmentalRegulationPolicy ..|> PolicyStrategy
IncentivesPolicy ..|> PolicyStrategy
@enduml
```

## Flusso principale (cambio policy e tick)

```plantuml
@startuml
actor Giocatore
participant GameViewController as UI
participant GameController as GC
participant City
participant PolicyManager as PM
participant TickEngine as TE
participant EventSystem as ES

Giocatore -> UI : seleziona policy
UI -> GC : setPolicy(policy)
GC -> City : setPolicy(policy)
City -> PM : setPolicy(policy)
City -> UI : update(city)
UI -> ES : update(city)
ES --> UI : mostra notifica

Giocatore -> UI : +1 tick
UI -> GC : nextTick()
GC -> TE : tick()
TE -> PM : applyPolicy(tempState)
TE -> City : applyTickResults(...)
@enduml
```

## Note per sviluppi futuri
Al momento la policy attiva non viene ancora salvata su file (quando verranno completati `SaveManager`/`LoadManager` basterà salvare un identificativo della policy) e i pulsanti nel menu sono istanziati direttamente in `GameViewController`; in futuro si potrebbero spostare in una factory dedicata come fatto per gli edifici.