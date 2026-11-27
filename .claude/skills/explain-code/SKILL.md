---
name: explain-code
description: Erklärt Java-Code, Klassen, Methoden und komplexe Abläufe verständlich und strukturiert. Automatisch verwenden, wenn der Nutzer fragt, wie ein Stück Code funktioniert, eine Analyse einer Java-Datei anfordert oder `/explain-code` aufruft.
argument-hint: "[Pfad/zur/Datei.java oder Methodenname]"
allowed-tools: Read, Grep, Glob
---

# Java Code-Erklärung

Wenn du Java-Code erklärst, gehe schrittweise und praxisnah vor. Vermeide es, jede einzelne Zeile trivial nachzuerzählen, sondern erkläre die Architektur und die Absicht dahinter.

## Vorgehensweise

1. **Kontext erfassen:** Lies die angegebene Datei oder relevante Klassen mit `Read` oder `Grep`, um Abhängigkeiten und Aufrufer zu verstehen.
2. **Aufbau der Erklärung:** Strukturiere deine Antwort immer nach folgendem Schema:

### 1. Zweck & Zusammenfassung (TL;DR)
* Beschreibe in 2–3 Sätzen, **was** dieser Code fachlich tut und **warum** er existiert.

### 2. Schritt-für-Schritt-Ablauf
* Erkläre den Daten- und Kontrollfluss logisch (vom Input bis zum Return-Wert).
* Verwende bei komplexen Verzweigungen, Schleifen oder Java-Streams ein einfaches ASCII-Flussdiagramm oder eine nummerierte Liste.

### 3. Java- & Framework-Besonderheiten
Hebe wichtige technische Details hervor, falls vorhanden:
* **Annotationen & Magic:** Was bewirken Spring/Jakarta-Annotationen (z. B. `@Transactional`, `@Async`, `@Bean`, `@Cacheable`) hier konkret?
* **Streams & Optionals:** Was passiert in funktionalen Pipelines (`map`, `flatMap`, `orElseThrow`)?
* **Concurrency & State:** Gibt es veränderlichen Zustand (Mutable State), Thread-Safety-Probleme oder Synchronisation?

### 4. Side-Effects & Fehlerbehandlung
* **Seiteneffekte:** Welche externen Systeme werden verändert (Datenbank-Writes, REST-Calls, Events, Datei-I/O)?
* **Exceptions:** Welche Exceptions können fliegen, und wo werden sie abgefangen oder weitergeworfen?

### 5. Stolpersteine & Verbesserungspotenzial (Optional)
* Weise kurz darauf hin, falls dir offensichtliche Bugs, Performance-Engpässe (z. B. N+1-Queries) oder veraltete Java-Muster auffallen.
