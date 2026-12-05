package it.unisa.diem.softeng.aulin.ui;

/**
 * @brief Ampiezza temporale della vista selezionabile nella dashboard di controllo.
 *
 * Definisce le quattro granularità previste dai requisiti della dashboard.
 *
 * @see DashboardController
 */
public enum Periodo {
    /** Vista giornaliera suddivisa in fasce di un'ora. */
    GIORNALIERO("Giornaliero"),
    /** Vista settimanale a griglia aule per giorni. */
    SETTIMANALE("Settimanale"),
    /** Vista mensile in formato calendario. */
    MENSILE("Mensile"),
    /** Vista annuale con conteggi mensili per aula. */
    ANNUALE("Annuale");

    /** @brief Etichetta descrittiva in lingua italiana per i controlli dell'interfaccia. */
    private final String etichetta;

    /**
     * @brief Inizializza la costante con la relativa etichetta localizzata in italiano.
     *
     * @param[in] etichetta Testo da mostrare nei selettori della GUI.
     */
    Periodo(String etichetta) {
        this.etichetta = etichetta;
    }

    /**
     * @brief Restituisce l'etichetta in lingua italiana associata al periodo (NF11).
     *
     * @return Etichetta leggibile dall'operatore.
     */
    @Override
    public String toString() {
        return etichetta;
    }
}