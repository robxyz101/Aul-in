package it.unisa.diem.softeng.aulin.model;

/**
 * @brief Modalità di visualizzazione grafica dell'interfaccia utente.
 *
 * Definisce i temi cromatici supportati dall'applicazione per l'accessibilità
 * e il comfort visivo. Ogni valore ha un'etichetta in italiano, mostrata nell'interfaccia.
 *
 * @see Impostazioni
 */
public enum ModalitaVisualizzazione {
    /** Tema grafico predefinito standard. */
    NORMALE("Normale"),
    /** Tema ad alto contrasto (rapporto di contrasto testo/sfondo >= 4,5:1). */
    HIGH_CONTRAST("High Contrast"),
    /** Tema con tonalità calde per ridurre l'affaticamento visivo. */
    EYE_REST("Eye Rest");

    private final String etichetta;

    /**
     * @brief Associa al valore la sua etichetta in italiano.
     *
     * @param[in] etichetta Testo mostrato all'operatore.
     */
    ModalitaVisualizzazione(String etichetta) {
        this.etichetta = etichetta;
    }

    /**
     * @brief Restituisce l'etichetta in italiano della modalità.
     *
     * @return Etichetta mostrata nell'interfaccia (ad esempio "High Contrast").
     */
    @Override
    public String toString() {
        return etichetta;
    }
}