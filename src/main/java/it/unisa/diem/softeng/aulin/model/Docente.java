package it.unisa.diem.softeng.aulin.model;

import java.util.Locale;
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
        assegnaCampi(mail, nome, cognome);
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
        assegnaCampi(mail, nome, cognome);
    }

    
    /**
     * @brief Valida tutti i campi e solo dopo li assegna, così un errore lascia l'oggetto invariato.
     * Viene richiamato dal costruttore e dal metodo modifica(), seguono la stessa logica.
     * 
     * @see Docente()
     * @see modifica()
     *
     * @throws ValidazioneException se un campo è vuoto o l' e-mail non è valida.
     */
    private void assegnaCampi (String mail, String nome, String cognome){
        String e = Formati.formattaStringa(mail).toLowerCase(Locale.ROOT);
        String n = Formati.formattaStringa(nome);
        String c = Formati.formattaStringa(cognome);
        if(e.isEmpty()){
            throw new ValidazioneException("email", "L'e-mail istituzionale è obbligatoria.");
        }
        if(!Formati.isEmailValida(e)){
            throw new ValidazioneException ("email", "L'e-mail \"" +e+ "\"non ha formato valido.");
        }
        if(n.isEmpty()){
            throw new ValidazioneException("nome", "Il nome del docente è obbligatorio.");
        }
        if(c.isEmpty()){
            throw new ValidazioneException("cognome", "Il cognome del docente è obbligatorio.");
        }
        this.mail = e;
        this.nome = n;
        this.cognome = c;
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
        if( this == o){
            return true;
        }
        if(!(o instanceof Docente)){
            return false;
        }
        Docente other = (Docente) o;
        return this.mail.equalsIgnoreCase(other.mail);
    }

    /**
     * @brief Calcola il codice hash basato sull'indirizzo mail in minuscolo, coerente con equals().
     *
     * @return Valore hash del docente.
     *
     * @see equals
     */
    @Override
    public int hashCode() {
        return mail.toLowerCase(Locale.ROOT).hashCode();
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