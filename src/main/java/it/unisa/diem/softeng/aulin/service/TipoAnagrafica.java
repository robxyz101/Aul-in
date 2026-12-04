package it.unisa.diem.softeng.aulin.service;

/**
 * @brief Identifica la tipologia di anagrafica gestita dal servizio.
 *
 * Permette di distinguere le diverse categorie di dati anagrafici
 * utilizzate dall'applicazione per la gestione delle risorse (aule,
 * docenti ed edifici).
 */
public enum TipoAnagrafica {

    /** Identifica l'anagrafica delle aule. */
    AULE,

    /** Identifica l'anagrafica dei docenti. */
    DOCENTI,

    /** Identifica l'anagrafica degli edifici. */
    EDIFICI
}