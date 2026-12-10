package it.unisa.diem.softeng.aulin;

import it.unisa.diem.softeng.aulin.service.AulaService;
import it.unisa.diem.softeng.aulin.service.DocenteService;
import it.unisa.diem.softeng.aulin.service.EdificioService;
import it.unisa.diem.softeng.aulin.service.ImpostazioniService;
import it.unisa.diem.softeng.aulin.service.NotificaMailService;
import it.unisa.diem.softeng.aulin.service.NotificaNullService;
import it.unisa.diem.softeng.aulin.service.NotificaService;
import it.unisa.diem.softeng.aulin.service.PrenotazioneService;
import it.unisa.diem.softeng.aulin.service.RicercaService;
import it.unisa.diem.softeng.aulin.storage.ArchivioDati;
import it.unisa.diem.softeng.aulin.storage.ArchivioException;
import it.unisa.diem.softeng.aulin.storage.ArchivioFile;
import it.unisa.diem.softeng.aulin.ui.AulinApp;
import it.unisa.diem.softeng.aulin.ui.Servizi;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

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
        //cartella dei dati nella home dell'utente, valida su qualunque sistema operativo
        Path cartella = Paths.get(System.getProperty("user.home"), ".aulin");
        ArchivioFile archivio = new ArchivioFile(cartella.resolve("archivio.json"),
                cartella.resolve("impostazioni.json"));
        try {
            archivio.carica();
        } catch (ArchivioException e) {
            //archivio illeggibile: si mostra solo l'errore, senza scrivere sui file
            AulinApp.avviaConErrore(e.getMessage());
            return;
        }

        NotificaService notificaService = creaNotificaService(archivio, cartella.resolve("smtp.properties"));

        Servizi servizi = new Servizi(
                new AulaService(archivio),
                new EdificioService(archivio),
                new DocenteService(archivio),
                new PrenotazioneService(archivio, notificaService),
                new RicercaService(archivio),
                new ImpostazioniService(archivio));

        AulinApp.avvia(servizi);
    }

    /**
     * @brief Sceglie la realizzazione di NotificaService in base alla configurazione SMTP.
     *
     * Se il file di configurazione esiste ed è leggibile ne copia le proprietà nelle proprietà
     * di sistema, da cui le legge NotificaMailService, e restituisce quest'ultimo;
     * altrimenti restituisce NotificaNullService. Il mittente è il valore della chiave
     * @c aulin.mittente oppure, se assente, l'account di invio indicato da @c mail.smtp.user.
     *
     * @param[in] archivio Archivio da cui il servizio di posta legge le impostazioni.
     * @param[in] configurazioneSmtp Percorso del file @c smtp.properties.
     *
     * @return Il servizio di notifica da fornire a PrenotazioneService.
     */
    private static NotificaService creaNotificaService(ArchivioDati archivio, Path configurazioneSmtp) {
        if (!Files.isRegularFile(configurazioneSmtp)) {
            return new NotificaNullService();
        }

        Properties proprieta = new Properties();
        try (Reader lettore = Files.newBufferedReader(configurazioneSmtp, StandardCharsets.UTF_8)) {
            proprieta.load(lettore);
        } catch (IOException e) {
            //configurazione illeggibile: l'applicazione funziona comunque, senza notifiche
            return new NotificaNullService();
        }

        for (String chiave : proprieta.stringPropertyNames()) {
            System.setProperty(chiave, proprieta.getProperty(chiave));
        }

        //senza un mittente esplicito si usa l'account con cui si effettua l'invio
        String mittente = proprieta.getProperty("aulin.mittente", proprieta.getProperty("mail.smtp.user"));
        return new NotificaMailService(archivio, mittente);
    }
}