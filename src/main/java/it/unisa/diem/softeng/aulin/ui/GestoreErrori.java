package it.unisa.diem.softeng.aulin.ui;

import it.unisa.diem.softeng.aulin.model.ValidazioneException;
import it.unisa.diem.softeng.aulin.service.RiferimentoPendenteException;
import it.unisa.diem.softeng.aulin.service.SovrapposizioneException;
import it.unisa.diem.softeng.aulin.storage.ArchivioException;

/**
 * @brief Classe di utilità priva di stato per la traduzione delle eccezioni in messaggi per l'operatore.
 *
 * Centralizza la formattazione dei messaggi di errore in lingua italiana (NF11) per
 * @ref ValidazioneException, @ref SovrapposizioneException (con elenco completo dei conflitti),
 * @ref RiferimentoPendenteException (con elenco completo di prenotazioni o aule collegate)
 * e @ref ArchivioException (unica dipendenza controllata del package @c ui da @c storage).
 *
 * @see ValidazioneException
 * @see SovrapposizioneException
 * @see RiferimentoPendenteException
 * @see ArchivioException
 */
public final class GestoreErrori {

    /**
     * @brief Costruttore privato per impedire l'istanziazione della classe di utilità.
     */
    private GestoreErrori() {
    }

    /**
     * @brief Traduce un'eccezione in un messaggio leggibile e completo per l'operatore (IU2.1, IU2.2).
     *
     * Gestisce in modo specifico @ref ValidazioneException, @ref SovrapposizioneException,
     * @ref RiferimentoPendenteException e @ref ArchivioException, fornendo un messaggio
     * generico sicuro per eventuali altre eccezioni impreviste.
     *
     * @param[in] e Eccezione sollevata durante l'esecuzione di un'operazione.
     * 
     * @return Messaggio descrittivo in italiano pronto per essere mostrato in UI (mai @c null).
     * 
     * @pre e != null
     * 
     * @post Restituisce una stringa non vuota comprendente tutti i dettagli rilevanti dell'eccezione.
     */
    public static String messaggioPer(Exception e) {
        return null;
    }

    /**
     * @brief Estrae il nome del campo associato a un errore di validazione per evidenziarlo nella maschera (IU2.1).
     *
     * @param[in] e Eccezione di validazione sollevata da un'entità di @c model o da un servizio.
     * 
     * @return Identificativo del campo errato contenuto in @c e.
     * 
     * @pre e != null
     *
     * @post Il valore restituito coincide con @c e.getCampo().
     */
    public static String campoErrato(ValidazioneException e) {
        return null;
    }
}