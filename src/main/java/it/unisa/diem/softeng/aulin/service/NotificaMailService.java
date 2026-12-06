package it.unisa.diem.softeng.aulin.service;

import it.unisa.diem.softeng.aulin.model.Prenotazione;
import it.unisa.diem.softeng.aulin.storage.ArchivioDati;
import jakarta.mail.Message;
import java.util.List;

/**
 * @brief Realizzazione di NotificaService basata sull'invio di e-mail tramite server SMTP.
 *
 * Utilizza l'indirizzo di sistema di Aul-In come mittente.
 * A ogni invio verifica dinamicamente lo stato delle notifiche nelle impostazioni dell'archivio:
 * se disattivate, restituisce NON_ATTIVO senza contattare il server SMTP.
 * L'invio viene eseguito in modo sincrono nel thread chiamante (l'esecuzione in background
 * è demandata al livello UI per non bloccare l'interfaccia). Un fallimento del server SMTP non annulla
 * l'operazione sulla prenotazione, memorizza il messaggio in ultimoInvioFallito per consentire il reinvio
 * e restituisce FALLITO.
 *
 * @invariant archivio != null
 * @invariant mittenteSistema != null && !mittenteSistema.trim().isEmpty()
 *
 * @see NotificaService
 * @see ArchivioDati
 */
public class NotificaMailService implements NotificaService {

    private final ArchivioDati archivio;
    private final String mittenteSistema;
    private Message ultimoInvioFallito;

    /**
     * @brief Costruisce il servizio di notifica e-mail collegandolo all'archivio e al mittente di sistema.
     *
     * @param[in] archivio Archivio dati da cui leggere dinamicamente lo stato di attivazione delle notifiche.
     * @param[in] mittenteSistema Indirizzo e-mail di sistema utilizzato come mittente delle comunicazioni.
     *
     * @pre archivio != null
     * @pre mittenteSistema != null && !mittenteSistema.trim().isEmpty()
     *
     * @post Il servizio è pronto a inviare notifiche SMTP e non ha alcun invio fallito in sospeso.
     */
    public NotificaMailService(ArchivioDati archivio, String mittenteSistema) {
        this.archivio = archivio;
        this.mittenteSistema = mittenteSistema;
    }

    /**
     * @brief Invia un'e-mail di conferma al docente per le prenotazioni indicate.
     *
     * Se le notifiche risultano disattivate nelle impostazioni correnti dell'archivio,
     * non contatta il server SMTP e restituisce NON_ATTIVO.
     * Per una serie ricorrente la data di termine riportata nel corpo è la data dell'ultima occorrenza.
     *
     * @param[in] prenotazioni Elenco non vuoto delle prenotazioni confermate.
     *
     * @pre prenotazioni != null && !prenotazioni.isEmpty()
     *
     * @return INVIATO se recapitata, FALLITO in caso di errore SMTP, NON_ATTIVO se l'invio è disattivato.
     *
     * @post In caso di fallimento il messaggio preparato è salvato per un successivo reinviaNotifica().
     */
    @Override
    public EsitoInvio inviaConferma(List<Prenotazione> prenotazioni) {
        return EsitoInvio.NON_ATTIVO;
    }

    /**
     * @brief Invia un'e-mail di notifica modifica al docente per le prenotazioni aggiornate.
     *
     * @param[in] prenotazioni Elenco non vuoto delle prenotazioni modificate.
     *
     * @pre prenotazioni != null && !prenotazioni.isEmpty()
     *
     * @return INVIATO se recapitata, FALLITO in caso di errore SMTP, NON_ATTIVO se l'invio è disattivato.
     *
     * @post In caso di fallimento il messaggio preparato è salvato per un successivo reinviaNotifica().
     */
    @Override
    public EsitoInvio inviaModifica(List<Prenotazione> prenotazioni) {
        return EsitoInvio.NON_ATTIVO;
    }

    /**
     * @brief Invia un'e-mail di notifica cancellazione al docente per le prenotazioni eliminate.
     *
     * @param[in] prenotazioni Elenco non vuoto delle prenotazioni cancellate.
     *
     * @pre prenotazioni != null && !prenotazioni.isEmpty()
     *
     * @return INVIATO se recapitata, FALLITO in caso di errore SMTP, NON_ATTIVO se l'invio è disattivato.
     *
     * @post In caso di fallimento il messaggio preparato è salvato per un successivo reinviaNotifica().
     */
    @Override
    public EsitoInvio inviaCancellazione(List<Prenotazione> prenotazioni) {
        return EsitoInvio.NON_ATTIVO;
    }

    /**
     * @brief Ritenta l'invio tramite SMTP dell'ultimo messaggio non recapitato.
     *
     * @return INVIATO se il reinvio riesce, FALLITO se l'errore persiste,
     *         NON_ATTIVO se le notifiche sono disattivate o non esiste alcun invio fallito.
     *
     * @post Se l'invio riesce, ultimoInvioFallito viene azzerato (impostato a null).
     */
    @Override
    public EsitoInvio reinviaNotifica() {
        return EsitoInvio.NON_ATTIVO;
    }
}