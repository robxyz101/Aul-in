package it.unisa.diem.softeng.aulin.ui;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Prenotazione;
import it.unisa.diem.softeng.aulin.model.ValidazioneException;
import it.unisa.diem.softeng.aulin.service.RiferimentoPendenteException;
import it.unisa.diem.softeng.aulin.service.SovrapposizioneException;
import it.unisa.diem.softeng.aulin.storage.ArchivioException;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * @brief Classe di utilità priva di stato per la traduzione delle eccezioni in messaggi per l'operatore.
 *
 * Centralizza la formattazione dei messaggi di errore in lingua italiana per
 * ValidazioneException, SovrapposizioneException (con elenco completo dei conflitti),
 * RiferimentoPendenteException (con elenco completo di prenotazioni o aule collegate)
 * e ArchivioException (unica dipendenza controllata del package @c ui da @c storage).
 *
 * @see ValidazioneException
 * @see SovrapposizioneException
 * @see RiferimentoPendenteException
 * @see ArchivioException
 */
public final class GestoreErrori {

    /** @brief Formato delle date nei messaggi. */
    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /**
     * @brief Costruttore privato per impedire l'istanziazione della classe di utilità.
     */
    private GestoreErrori() {
        throw new AssertionError("Classe non istanziabile.");
    }

    /**
     * @brief Traduce un'eccezione in un messaggio leggibile e completo per l'operatore.
     *
     * Gestisce in modo specifico ValidazioneException, SovrapposizioneException,
     * RiferimentoPendenteException e ArchivioException, fornendo un messaggio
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
        if (e instanceof ValidazioneException) {
            return e.getMessage();
        }

        if (e instanceof SovrapposizioneException) {
            List<Prenotazione> conflitti = ((SovrapposizioneException) e).getConflitti();
            return "Conflitto: nulla è stato salvato.\nLe seguenti prenotazioni occupano già l'aula o il docente:\n\n"
                    + formattaPrenotazioni(conflitti);
        }

        if (e instanceof RiferimentoPendenteException) {
            RiferimentoPendenteException rifException = (RiferimentoPendenteException) e;
            StringBuilder info = new StringBuilder("Cancellazione non consentita: esistono elementi collegati.\n");
            if (!rifException.getAuleCollegate().isEmpty()) {
                List<String> auleCollegate = new ArrayList<>();
                for (Aula a : rifException.getAuleCollegate()) {
                    auleCollegate.add(a.getNome() + " (" + a.getEdificio().toString() + ")");
                }
                info.append("\nAule con prenotazioni: \n" + String.join(", ", auleCollegate) + "\n");
            }
            info.append("\nPrenotazioni collegate:\n" + formattaPrenotazioni(rifException.getPrenotazioniCollegate()));
            return info.toString();
        }

        if (e instanceof ArchivioException) {
            return "Errore di lettura o scrittura dell'archivio.\n\n" + e.getMessage();
        }

        return "Si è verificato un errore imprevisto: " + e.getMessage();
    }

    /**
     * @brief Estrae il nome del campo associato a un errore di validazione per evidenziarlo nella maschera.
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
        return e.getCampo();
    }

    /**
     * @brief Formatta le prenotazioni indicate, una per riga, con data, aula, docente e fascia oraria.
     *
     * @param[in] prenotazioni Elenco delle prenotazioni da formattare.
     *
     * @return Stringa formattata con una riga per ciascuna prenotazione.
     */
    private static String formattaPrenotazioni(List<Prenotazione> prenotazioni) {
        StringBuilder info = new StringBuilder();
        for (Prenotazione p : prenotazioni) {
            info.append("• " + p.getData().format(FORMATO_DATA)
                    + ": " + p.getAula().getNome() + " (" + p.getAula().getEdificio().toString() + ")"
                    + ", " + p.getDocente().getCognome() + " " + p.getDocente().getNome()
                    + ", " + p.getOrarioInizio() + "–" + p.getOrarioFine()
                    + "\n");
        }
        return info.toString();
    }
}