package it.unisa.diem.softeng.aulin.model;

/**
 * @brief Rappresenta un edificio registrato nell'anagrafica dipartimentale.
 *
 * Ogni edificio è identificato univocamente dal proprio nome, memorizzato senza
 * spazi iniziali o finali e confrontato senza distinzione tra maiuscole e minuscole.
 *
 * @invariant nome != null && !nome.trim().isEmpty()
 *
 * @see Aula
 */
public class Edificio {
    private String nome;

    /**
     * @brief Costruisce un nuovo edificio validandone il nome.
     *
     * @param[in] nome Nominativo dell'edificio.
     *
     * @pre nome != null && !nome.trim().isEmpty()
     *
     * @post getNome().equals(nome.trim())
     *
     * @throws ValidazioneException Se nome è nullo o vuoto.
     */
    public Edificio(String nome) {
        assegnaCampi(nome);
    }

    /**
     * @brief Restituisce il nome dell'edificio.
     *
     * @return Nome dell'edificio.
     */
    public String getNome() {
        return nome;
    }

    /**
     * @brief Aggiorna il nome dell'edificio verificando le invarianti.
     *
     * Contiene la stessa logica del metodo modifica() delle altre entità del package model,
     * ma agisce sull'unico campo di Edificio.
     * 
     * @param[in] nome Nuovo nome dell'edificio.
     *
     * @pre nome != null && !nome.trim().isEmpty()
     *
     * @post getNome().equals(nome.trim())
     *
     * @throws ValidazioneException Se nome è nullo o vuoto (lo stato precedente resta invariato).
     */
    public void setNome(String nome) {
        assegnaCampi(nome);
    }

    /**
     * @brief Confronta due edifici in base al nome, senza distinzione tra maiuscole e minuscole.
     *
     * @param[in] o Oggetto da confrontare con l'istanza corrente.
     *
     * @return true se o è un Edificio con lo stesso nome, false altrimenti.
     */
    @Override
    public boolean equals(Object o) {
        if(this == o)
            return true;
        if(!(o instanceof Edificio))
            return false;
        Edificio other = (Edificio) o;
        return this.nome.equalsIgnoreCase(other.nome);
    }

    /**
     * @brief Calcola il codice hash basato sul nome in minuscolo, coerente con equals().
     *
     * @return Valore hash dell'edificio.
     *
     * @see equals
     */
    @Override
    public int hashCode() {
        return nome.toLowerCase().hashCode();
    }

    /**
     * @brief Restituisce il testo con cui l'edificio è mostrato negli elenchi dell'interfaccia.
     *
     * @return Il nome dell'edificio.
     */
    @Override
    public String toString() {
        return nome;
    }

    /**
     * Valida i campi e solo dopo li assegna, così un errore lascia l'oggetto invariato.
     * Viene richiamato dal costruttore e da setNome(), in quanto la logica è la stessa.
     * 
     * @see Edificio()
     * @see setNome()
     * 
     * @throws ValidazioneException se un campo non è valido
     */
    private void assegnaCampi(String nome){
        String n = Formati.formattaStringa(nome);

        if (n.isEmpty()) 
            throw new ValidazioneException("nome", "Il nome dell'edificio è obbligatorio.");

        this.nome = n;
    }

}