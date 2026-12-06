package it.unisa.diem.softeng.aulin.model;

/**
 * @brief Tipologia di attività didattica o accademica associabile a una prenotazione.
 *
 * Classifica l'evento prenotato in un'aula secondo le categorie previste
 * dal dominio. Ogni valore ha un'etichetta in italiano, mostrata nell'interfaccia.
 *
 * @see Prenotazione
 */
public enum TipoAttivita {
    /** Lezione frontale o esercitazione didattica. */
    LEZIONE("Lezione"),
    /** Appello d'esame o prova di valutazione. */
    ESAME("Esame"),
    /** Seminario, conferenza o evento scientifico. */
    SEMINARIO("Seminario"),
    /** Altra attività istituzionale non rientrante nelle precedenti. */
    ALTRO("Altro");

    private final String etichetta;

    /**
     * @brief Associa al valore la sua etichetta in italiano.
     *
     * @param[in] etichetta Testo mostrato all'operatore.
     */
    TipoAttivita(String etichetta) {
        this.etichetta = etichetta;
    }

    /**
     * @brief Restituisce l'etichetta in italiano del tipo di attività.
     *
     * @return Etichetta mostrata nell'interfaccia (ad esempio "Lezione").
     */
    @Override
    public String toString() {
        return etichetta;
    }
}