package it.unisa.diem.softeng.aulin.model;

/**
 * @brief Eccezione non controllata per la violazione di vincoli di validazione.
 *
 * Viene lanciata dai costruttori e dai metodi di modifica delle entità del dominio
 * (e dai servizi applicativi) quando un dato è nullo, vuoto, malformato o duplicato.
 * Trasporta il nome del campo coinvolto per consentire all'interfaccia di evidenziarlo.
 *
 * @invariant getCampo() != null
 * @see Aula
 * @see Docente
 * @see Edificio
 * @see Prenotazione
 */
public class ValidazioneException extends RuntimeException {

    private static final long serialVersionUID = 1L;
    
    private final String campo;

    /**
     * @brief Costruisce una nuova eccezione di validazione associata a uno specifico campo.
     *
     * @param[in] campo Nome identificativo del campo che ha violato il vincolo.
     * @param[in] messaggio Descrizione del vincolo violato destinata all'operatore.
     *
     * @pre campo != null && !campo.trim().isEmpty()
     * @pre messaggio != null && !messaggio.trim().isEmpty()
     *
     * @post getCampo() restituisce il nome del campo e getMessage() il messaggio.
     */
    public ValidazioneException(String campo, String messaggio) {
        super(messaggio);
        this.campo = campo;
    }

    /**
     * @brief Restituisce il nome del campo che ha causato l'errore di validazione.
     *
     * @return Nome del campo coinvolto.
     */
    public String getCampo() {
        return campo;
    }
}