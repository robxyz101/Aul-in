package it.unisa.diem.softeng.aulin.model;

import java.util.Locale;

/**
 * @brief Rappresenta un'aula didattica o laboratorio prenotabile.
 *
 * Ogni aula è identificata univocamente dal proprio codice e contiene
 * informazioni relative alla denominazione, all'edificio in cui si trova,
 * al piano e alla capienza massima.
 *
 * L'edificio è rappresentato direttamente mediante un oggetto Edificio,
 * consentendo di mantenere il collegamento con la relativa anagrafica.
 *
 * @invariant codice != null && !codice.trim().isEmpty()
 * @invariant nome != null && !nome.trim().isEmpty()
 * @invariant edificio != null
 * @invariant piano != null && !piano.trim().isEmpty()
 * @invariant capienza > 0
 *
 * @see Prenotazione
 * @see Edificio
 */

public class Aula {

    private String codice;
    private String nome;
    private Edificio edificio;
    private String piano;
    private int capienza;

    /**
     * @brief Costruisce una nuova aula validando i campi obbligatori.
     *
     * L'aula viene associata direttamente all'oggetto Edificio ricevuto,
     * mantenendo il riferimento all'entità presente nel modello.
     *
     * @param[in] codice Codice identificativo univoco dell'aula.
     * @param[in] nome Nominativo dell'aula.
     * @param[in] edificio Oggetto Edificio in cui si trova l'aula.
     * @param[in] piano Piano o livello dell'edificio.
     * @param[in] capienza Numero massimo di posti disponibili.
     *
     * @pre codice != null && codice.trim().matches("^[A-Za-z0-9-]{2,15}$")
     * @pre nome != null && !nome.trim().isEmpty()
     * @pre edificio != null
     * @pre piano != null && !piano.trim().isEmpty()
     * @pre capienza > 0
     *
     * @post getCodice() restituisce il codice normalizzato in maiuscolo.
     * @post getNome(), getPiano() restituiscono i rispettivi valori normalizzati.
     * @post getEdificio() restituisce l'oggetto Edificio ricevuto.
     *
     * @throws ValidazioneException Se uno dei parametri non rispetta
     * i vincoli previsti.
     */
    public Aula(String codice, String nome, Edificio edificio, String piano, int capienza) {
        assegnaCampi(codice, nome, edificio, piano, capienza);
    }

    /**
     * @brief Aggiorna i dati dell'aula.
     *
     * Modifica il codice identificativo, il nominativo, l'edificio,
     * il piano e la capienza dell'aula.
     * L'aggiornamento deve avvenire atomicamente: se uno dei parametri
     * non è valido, lo stato precedente dell'oggetto deve essere mantenuto.
     *
     * @param[in] codice Nuovo codice identificativo dell'aula.
     * @param[in] nome Nuovo nominativo dell'aula.
     * @param[in] edificio Nuovo oggetto Edificio associato all'aula.
     * @param[in] piano Nuovo piano dell'aula.
     * @param[in] capienza Nuova capienza massima.
     *
     * @pre Tutti i parametri rispettano le stesse precondizioni del costruttore.
     *
     * @post Tutti i campi dell'aula risultano aggiornati e normalizzati.
     *
     * @throws ValidazioneException Se almeno un parametro non rispetta
     * i vincoli previsti. Lo stato precedente rimane invariato.
     */
    public void modifica(String codice, String nome, Edificio edificio, String piano, int capienza) {
        assegnaCampi(codice, nome, edificio, piano, capienza);
    }

    /**
     * @brief Verifica se la capienza dell'aula soddisfa una soglia minima.
     *
     * @param[in] capienzaMinima Numero minimo di posti richiesti.
     *
     * @return true se la capienza dell'aula è maggiore o uguale
     * alla soglia richiesta, false altrimenti.
     */
    public boolean haCapienzaSufficiente(int capienzaMinima) {
        return capienza >= capienzaMinima;
    }

    /**
     * @brief Restituisce il codice identificativo dell'aula.
     *
     * @return Codice identificativo normalizzato in maiuscolo.
     */
    public String getCodice() {
        return codice;
    }

    /**
     * @brief Restituisce il nominativo dell'aula.
     *
     * @return Nome dell'aula.
     */
    public String getNome() {
        return nome;
    }

    /**
     * @brief Restituisce l'edificio in cui è situata l'aula.
     *
     * @return Oggetto Edificio associato all'aula.
     */
    public Edificio getEdificio() {
        return edificio;
    }

    /**
     * @brief Restituisce il piano o il livello in cui è situata l'aula.
     *
     * @return Piano dell'aula.
     */
    public String getPiano() {
        return piano;
    }

    /**
     * @brief Restituisce la capienza massima dell'aula.
     *
     * @return Numero massimo di posti disponibili.
     */
    public int getCapienza() {
        return capienza;
    }

    /**
     * @brief Confronta due aule in base al codice, senza distinzione tra maiuscole e minuscole.
     *
     * @param[in] o Oggetto da confrontare.
     *
     * @return true se l'oggetto è un'Aula con lo stesso codice, false altrimenti.
     */
    @Override
    public boolean equals(Object o) {
        if(this == o)
            return true;
        if(!(o instanceof Aula))
            return false;
        Aula other = (Aula) o;
        return this.codice.equalsIgnoreCase(other.codice);
    }

    /**
     * @brief Calcola il codice hash dell'aula.
     *
     * Il calcolo si basa sul codice normalizzato in maiuscolo, coerentemente
     * con il metodo equals().
     *
     * @return Codice hash dell'aula.
     *
     * @see equals
     */
    @Override
    public int hashCode() {
        return codice.toUpperCase().hashCode();
    }

    /**
     * @brief Restituisce il testo con cui l'aula è mostrata negli elenchi dell'interfaccia.
     *
     * @return Il codice dell'aula.
     */
    @Override
    public String toString() {
        return codice;
    }

    /**
     * Valida tutti i campi e solo dopo li assegna, così un errore lascia l'oggetto invariato.
     * Viene richiamato dal costruttore e da modifica(), in quanto la logica è la stessa.
     * 
     * @see Aula()
     * @see modifica()
     * 
     * @throws ValidazioneException se un campo non è valido
     */
    private void assegnaCampi(String codice, String nome, Edificio edificio, String piano, int capienza){
        String c = Formati.formattaStringa(codice).toUpperCase();
        String n = Formati.formattaStringa(nome);
        String p = Formati.formattaStringa(piano);

        if (c.isEmpty()) {
            throw new ValidazioneException("codice", "Il codice dell'aula è obbligatorio.");
        }
        if (!Formati.isCodiceAulaValido(c)) {
            throw new ValidazioneException("codice", "Il codice deve contenere da 2 a 15 caratteri tra lettere, cifre e trattino.");
        }
        if (n.isEmpty()) {
            throw new ValidazioneException("nome", "Il nome dell'aula è obbligatorio.");
        }
        if (edificio == null) {
            throw new ValidazioneException("edificio", "Selezionare l'edificio dell'aula tra quelli registrati.");
        }
        if (p.isEmpty()) {
            throw new ValidazioneException("piano", "Il piano dell'aula è obbligatorio.");
        }
        if (capienza <= 0) {
            throw new ValidazioneException("capienza", "La capienza deve essere un numero intero maggiore di zero.");
        }
        this.codice = c;
        this.nome = n;
        this.edificio = edificio;
        this.piano = p;
        this.capienza = capienza;
    }

}