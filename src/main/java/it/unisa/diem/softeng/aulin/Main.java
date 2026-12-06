package it.unisa.diem.softeng.aulin;

/**
 * @brief Punto di ingresso dell'applicazione: compone i moduli e avvia l'interfaccia grafica.
 *
 * Istanzia @c ArchivioFile con i percorsi di @c archivio.json e @c impostazioni.json nella
 * cartella @c ~/.aulin e carica l'archivio. Se il caricamento fallisce
 * avvia l'interfaccia nella sola modalità di segnalazione dell'errore, senza scrivere
 * sui file. Altrimenti sceglie la realizzazione di @c NotificaService
 * (@c NotificaMailService se esiste @c smtp.properties, @c NotificaNullService in caso
 * contrario), istanzia i servizi applicativi, li raccoglie in @c Servizi
 * e avvia l'interfaccia.
 *
 * Non contiene logica applicativa: è considerata parte dell'interfaccia utente ed è
 * quindi esclusa dagli unit test .
 *
 * @see it.unisa.diem.softeng.aulin.storage.ArchivioFile
 * @see it.unisa.diem.softeng.aulin.service.NotificaService
 * @see it.unisa.diem.softeng.aulin.ui.Servizi
 * @see it.unisa.diem.softeng.aulin.ui.AulinApp
 */
public class Main {

    /**
     * @brief Avvia l'applicazione Aul-In.
     *
     * Carica l'archivio con @c ArchivioFile.carica(): in caso di @c ArchivioException invoca
     * @c AulinApp.avviaConErrore(messaggio) e termina; altrimenti crea il servizio di notifica
     * e i servizi applicativi, li raccoglie in @c Servizi e invoca @c AulinApp.avvia(servizi).
     *
     * @param[in] args Argomenti della riga di comando, non utilizzati.
     *
     * @post L'interfaccia grafica è avviata con i servizi applicativi, oppure mostra
     *       l'errore di caricamento dell'archivio e l'archivio su file resta invariato.
     */
    public static void main(String[] args) {

    }
}