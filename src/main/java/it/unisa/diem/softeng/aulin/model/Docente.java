package it.unisa.diem.softeng.aulin.model;

/**
 * @brief Rappresenta un docente titolare o richiedente di prenotazioni.
 *
 * Identificato univocamente dall'indirizzo mail istituzionale,
 * memorizzato in minuscolo e privo di spazi superflui.
 *
 * @invariant mail != null && !mail.trim().isEmpty()
 * @invariant nome != null && !nome.trim().isEmpty()
 * @invariant cognome != null && !cognome.trim().isEmpty()
 *
 * @see Prenotazione
 */
public class Docente {
    private String mail;
    private String nome;
    private String cognome;

    /**
     * @brief Costruisce un nuovo docente validando mail, nome e cognome.
     *
     * @param[in] mail Indirizzo mail istituzionale univoco del docente.
     * @param[in] nome Nome proprio del docente.
     * @param[in] cognome Cognome del docente.
     *
     * @pre mail != null && mail.trim() rispetta il formato mail standard
     * @pre nome != null && !nome.trim().isEmpty()
     * @pre cognome != null && !cognome.trim().isEmpty()
     *
     * @post getMail().equals(mail.trim().toLowerCase())
     * @post getNome().equals(nome.trim()) && getCognome().equals(cognome.trim())
     *
     * @throws ValidazioneException Se la mail è malformata o uno dei campi è nullo/vuoto.
     */
    public Docente(String mail, String nome, String cognome) {

    }

    /**
     * @brief Aggiorna atomicamente i dati anagrafici del docente.
     *
     * @param[in] mail Nuovo indirizzo mail del docente.
     * @param[in] nome Nuovo nome del docente.
     * @param[in] cognome Nuovo cognome del docente.
     *
     * @pre mail != null && mail.trim() rispetta il formato mail standard
     * @pre nome != null && !nome.trim().isEmpty()
     * @pre cognome != null && !cognome.trim().isEmpty()
     *
     * @post Tutti gli attributi sono aggiornati e normalizzati.
     *
     * @throws ValidazioneException Se almeno un campo non è valido (lo stato resta invariato).
     */
    public void modifica(String mail, String nome, String cognome) {

    }

    /**
     * @brief Restituisce l'indirizzo mail del docente normalizzato in minuscolo.
     *
     * @return Mail del docente.
     */
    public String getMail() {
        return mail;
    }

    /**
     * @brief Restituisce il nome del docente.
     *
     * @return Nome del docente.
     */
    public String getNome() {
        return nome;
    }

    /**
     * @brief Restituisce il cognome del docente.
     *
     * @return Cognome del docente.
     */
    public String getCognome() {
        return cognome;
    }

    /**
     * @brief Confronta due docenti in base all'indirizzo mail, senza distinzione tra maiuscole e minuscole.
     *
     * @param[in] o Oggetto da confrontare.
     *
     * @return true se o è un Docente con la stessa mail, false altrimenti.
     */
    @Override
    public boolean equals(Object o) {
        return false;
    }

    /**
     * @brief Calcola il codice hash basato sull'indirizzo mail in minuscolo, coerente con equals().
     *
     * @return Valore hash del docente.
     *
     * @see #equals(Object)
     */
    @Override
    public int hashCode() {
        return 0;
    }

    /**
     * @brief Restituisce il testo con cui il docente è mostrato negli elenchi dell'interfaccia.
     *
     * @return Cognome e nome del docente, separati da uno spazio.
     */
    @Override
    public String toString() {
        return cognome + " " + nome;
    }
}