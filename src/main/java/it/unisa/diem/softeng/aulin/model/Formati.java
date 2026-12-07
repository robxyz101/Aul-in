package it.unisa.diem.softeng.aulin.model;

import java.util.regex.Pattern;

/**
 * @brief Classe di utilità priva di stato per i formati dei dati.
 *
 * Raccoglie in un solo punto le espressioni regolari del codice dell'aula
 * e della mail del docente, e il metodo che normalizza le stringhe inserite
 * dall'operatore, così ogni formato è definito una sola volta.
 *
 * @see Aula
 * @see Docente
 */
public final class Formati {
    private static final Pattern CODICE_AULA = Pattern.compile("^[A-Za-z0-9-]{2,15}$");
    private static final Pattern EMAIL = Pattern.compile(
        "^[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+(\\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*@([A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?\\.)+[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?$");

    /**
     * @brief Costruttore privato per impedire l'istanziazione della classe di utilità.
     */
    private Formati() {
        throw new AssertionError("Classe non istanziabile.");
    }

    /**
     * @brief Verifica se il codice rispetta il formato richiesto.
     *
     * @param[in] codice Codice dell'aula da verificare.
     *
     * @return true se il codice rispetta il formato, false altrimenti.
     *
     * @throws ValidazioneException Se codice è null.
     */
    public static boolean isCodiceAulaValido(String codice) {
        if(codice == null)
            throw new ValidazioneException("codice", "Il codice aula non può essere nullo.");
        return CODICE_AULA.matcher(codice).matches();
    }

    /**
     * @brief Verifica se la mail rispetta il formato richiesto.
     *
     * @param[in] email Indirizzo mail da verificare.
     *
     * @return true se la mail rispetta il formato, false altrimenti.
     *
     * @throws ValidazioneException Se email è null.
     */
    public static boolean isEmailValida(String email) {
        if(email == null)
            throw new ValidazioneException("mail", "La mail non può essere nulla.");
        return EMAIL.matcher(email).matches();
    }

    /**
     * @brief Normalizza una stringa eliminando gli spazi iniziali e finali.
     *
     * @param[in] stringa Testo da normalizzare.
     *
     * @return La stringa normalizzata.
     *
     * @throws ValidazioneException Se stringa è null.
     */
    public static String formattaStringa(String stringa) {
        if(stringa == null)
            throw new ValidazioneException("stringa", "La stringa non può essere nulla.");
        return stringa.trim();
    }
}