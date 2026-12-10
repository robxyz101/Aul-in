package it.unisa.diem.softeng.aulin.service;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Docente;
import it.unisa.diem.softeng.aulin.model.Prenotazione;
import it.unisa.diem.softeng.aulin.storage.ArchivioDati;
import jakarta.activation.DataHandler;
import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;

import java.io.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;
import java.util.function.UnaryOperator;

/**
 * @brief Realizzazione di NotificaService basata sull'invio di mail tramite server SMTP.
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

    private static final String MODELLO_HTML = "mail.html";
    private static final String NOME_ALLEGATO = "prenotazione-aulin.ics";
    private static final ZoneId FUSO_ORARIO = ZoneId.of("Europe/Rome");
    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("EEEE dd/MM/yyyy", Locale.ITALIAN);
    private static final DateTimeFormatter FORMATO_DATA_BREVE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_ORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FORMATO_UTC =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
    private static final String TIMEOUT_SMTP_MS = "10000";

    /**
     * @brief Costruisce il servizio di notifica mail collegandolo all'archivio e al mittente di sistema.
     *
     * @param[in] archivio Archivio dati da cui leggere dinamicamente lo stato di attivazione delle notifiche.
     * @param[in] mittenteSistema Indirizzo mail di sistema utilizzato come mittente delle comunicazioni.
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
        return invia("Conferma prenotazione", "è stata registrata la seguente prenotazione", prenotazioni, true);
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
        return invia("Modifica prenotazione", "la seguente prenotazione è stata modificata; i dati aggiornati sono", prenotazioni, true);
    }

    /**
     * @brief Invia una mail di notifica cancellazione al docente per le prenotazioni eliminate.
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
        return invia("Cancellazione prenotazione", "è stata cancellata la seguente prenotazione", prenotazioni, false);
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
    public synchronized EsitoInvio reinviaNotifica() {
        if (ultimoInvioFallito == null) {
            return EsitoInvio.NON_ATTIVO;
        }
        try {
            Transport.send(ultimoInvioFallito);
            ultimoInvioFallito = null;
            return EsitoInvio.INVIATO;
        } catch (MessagingException e) {
            return EsitoInvio.FALLITO;
        }
    }

    /**
     * @brief Invia un messaggio a ciascun docente coinvolto, se l'invio è attivo nelle impostazioni.
     *
     * @param oggetto       oggetto del messaggio
     * @param introduzione  frase introduttiva del messaggio
     * @param prenotazioni  prenotazioni dell'operazione
     * @param conCalendario true per aggiungere il collegamento a Google Calendar e l'allegato iCalendar
     * @return INVIATO, FALLITO se almeno un invio non riesce, NON_ATTIVO se l'invio è disattivato o non c'è nulla da notificare
     */
    private synchronized EsitoInvio invia(String oggetto, String introduzione, List<Prenotazione> prenotazioni, boolean conCalendario) {

        if (prenotazioni == null || prenotazioni.isEmpty() || !archivio.getImpostazioni().isNotificheAttive()) {
            return EsitoInvio.NON_ATTIVO;
        }

        Map<String, List<Prenotazione>> prenotazioniPerDocente = raggruppaPerDocente(prenotazioni);

        EsitoInvio esito = EsitoInvio.INVIATO;
        for (List<Prenotazione> elencoDocente : prenotazioniPerDocente.values()) {
            boolean inviato = provaInvioSingolo(oggetto, introduzione, elencoDocente, conCalendario);
            if (!inviato) {
                esito = EsitoInvio.FALLITO;
            }
        }

        return esito;
    }

    private static Map<String, List<Prenotazione>> raggruppaPerDocente(List<Prenotazione> prenotazioni) {
        // LinkedHashMap mantiene l'ordine originale dei docenti
        Map<String, List<Prenotazione>> perDocente = new LinkedHashMap<>();
        for (Prenotazione p : prenotazioni) {
            String mailDocente = p.getDocente().getMail();
            perDocente.computeIfAbsent(mailDocente, k -> new ArrayList<>()).add(p);
        }
        return perDocente;
    }

    private boolean provaInvioSingolo(String oggetto, String introduzione, List<Prenotazione> elencoDocente,
            boolean conCalendario) {

        Message messaggio = null;
        try {
            messaggio = componi(oggetto, introduzione, elencoDocente, conCalendario);
            Transport.send(messaggio);
            return true;
        } catch (MessagingException | RuntimeException e) {
            if (messaggio != null) {
                ultimoInvioFallito = messaggio;
            }
            return false;
        }
    }

    /**
     * @brief Compone il messaggio per il docente delle prenotazioni indicate: corpo
     * HTML ed eventuale allegato iCalendar.
     *
     * @param oggetto       oggetto del messaggio
     * @param introduzione  frase introduttiva
     * @param elenco        prenotazioni di un solo docente
     * @param conCalendario true per aggiungere il collegamento a Google Calendar e l'allegato iCalendar
     * @return il messaggio, con il mittente di sistema
     * @throws MessagingException se il messaggio non può essere composto
     */
    private Message componi(String oggetto, String introduzione, List<Prenotazione> elenco, boolean conCalendario)
        throws MessagingException {

        List<Prenotazione> ordinate = new ArrayList<>(elenco);
        ordinate.sort(Comparator.comparing(Prenotazione::getData));

        Prenotazione prima = ordinate.get(0);
        Docente docente = prima.getDocente();
        String titolo = prima.getTipologia() + " – " + prima.getDenominazione();

        Aula aula = prima.getAula();
        String luogo = aula.getCodice() + " – " + aula.getNome() + " (" + aula.getEdificio().getNome()
                + ", piano " + aula.getPiano() + ")";

        // 1. Intestazioni del messaggio (mittente, destinatario, oggetto, data)
        MimeMessage messaggio = new MimeMessage(creaSessioneSmtp());
        messaggio.setFrom(new InternetAddress(mittenteSistema));
        messaggio.setRecipients(Message.RecipientType.TO, InternetAddress.parse(docente.getMail()));
        messaggio.setSubject("Aul-In – " + oggetto, "UTF-8");
        messaggio.setSentDate(new Date());

        // 2. Corpo HTML + eventuale allegato .ics
        String googleUrl = conCalendario ? creaLinkGoogleCalendar(titolo, luogo, ordinate) : null;
        String html = creaHtml(oggetto, introduzione, docente, titolo, luogo, ordinate, googleUrl, conCalendario);

        MimeMultipart contenuto = new MimeMultipart("mixed");
        contenuto.addBodyPart(creaParteHtml(html));
        if (conCalendario) {
            String ics = creaIcs(titolo, luogo, ordinate);
            contenuto.addBodyPart(creaAllegatoCalendario(ics));
        }

        messaggio.setContent(contenuto);
        return messaggio;
    }

    private static MimeBodyPart creaParteHtml(String html) throws MessagingException {
        MimeBodyPart parte = new MimeBodyPart();
        parte.setContent(html, "text/html; charset=UTF-8");
        return parte;
    }

    private static MimeBodyPart creaAllegatoCalendario(String contenutoIcs) throws MessagingException {
        // text/calendar non ha un gestore predefinito in Jakarta Mail: va passato come array di byte
        byte[] bytesIcs = contenutoIcs.getBytes(StandardCharsets.UTF_8);
        ByteArrayDataSource sorgente = new ByteArrayDataSource(bytesIcs, "text/calendar; charset=UTF-8; method=PUBLISH");

        MimeBodyPart allegato = new MimeBodyPart();
        allegato.setDataHandler(new DataHandler(sorgente));
        allegato.setFileName(NOME_ALLEGATO);
        return allegato;
    }

    /**
     * @brief Crea la sessione SMTP, con autenticazione se è indicato un utente.
     *
     * @return la sessione di posta
     * @throws IllegalStateException se host o porta del server non sono configurati
     */
    private static Session creaSessioneSmtp() {
        String host = proprieta("mail.smtp.host", "MAIL_SMTP_HOST");
        String porta = proprieta("mail.smtp.port", "MAIL_SMTP_PORT");
        String utente = proprieta("mail.smtp.user", "MAIL_SMTP_USER");
        String password = proprieta("aulin.smtp.password", "AULIN_SMTP_PASSWORD");

        if (host == null || porta == null) {
            throw new IllegalStateException("Configurare mail.smtp.host e mail.smtp.port.");
        }

        boolean usaAutenticazione = !isVuota(utente);

        Properties configurazione = new Properties();
        configurazione.putAll(System.getProperties());
        configurazione.setProperty("mail.smtp.host", host);
        configurazione.setProperty("mail.smtp.port", porta);
        configurazione.setProperty("mail.smtp.auth", String.valueOf(usaAutenticazione));

        String starttls = proprieta("mail.smtp.starttls.enable", "MAIL_SMTP_STARTTLS");
        configurazione.setProperty("mail.smtp.starttls.enable", starttls != null ? starttls : "true");

        // Evita attese infinite se il server SMTP non risponde (10 secondi di default)
        impostaSeAssente(configurazione, "mail.smtp.connectiontimeout", TIMEOUT_SMTP_MS);
        impostaSeAssente(configurazione, "mail.smtp.timeout", TIMEOUT_SMTP_MS);
        impostaSeAssente(configurazione, "mail.smtp.writetimeout", TIMEOUT_SMTP_MS);

        if (!usaAutenticazione) {
            return Session.getInstance(configurazione);
        }

        final String smtpUser = utente;
        final String smtpPassword = password == null ? "" : password;

        return Session.getInstance(configurazione, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(smtpUser, smtpPassword);
            }
        });
    }

    /**
     * @brief Compone il corpo HTML del messaggio dal modello: aula, giorno, orario e
     * periodicità; per una serie riporta la data dell'ultima occorrenza come
     * data di termine.
     *
     * @param oggetto       oggetto del messaggio, usato come intestazione
     * @param introduzione  frase introduttiva
     * @param docente       destinatario
     * @param titolo        tipo e denominazione dell'attività
     * @param luogo         aula, edificio e piano
     * @param prenotazioni      prenotazioni del docente, ordinate per data
     * @param googleUrl     collegamento a Google Calendar, oppure null se non disponibile
     * @param conCalendario true per mostrare la sezione del calendario
     * @return il documento HTML
     * @throws IllegalStateException se il modello non è disponibile o non contiene le sezioni attese
     */
    private static String creaHtml(
        String oggetto,
        String introduzione,
        Docente docente,
        String titolo,
        String luogo,
        List<Prenotazione> prenotazioni,
        String googleUrl,
        boolean conCalendario) {

        Map<String, String> righeRiepilogo = preparaRigheRiepilogo(titolo, luogo, prenotazioni);
        String nomeDocente = docente.getNome() + " " + docente.getCognome();

        // 1. Sostituisce i campi fissi (prima dei dati utente, così eventuali "{{...}}" nei dati restano letterali)
        String html = caricaModello()
                .replace("{{OGGETTO}}", escapeHtml(oggetto))
                .replace("{{DOCENTE}}", escapeHtml(nomeDocente))
                .replace("{{INTRODUZIONE}}", escapeHtml(introduzione))
                .replace("{{ALLEGATO}}", escapeHtml(NOME_ALLEGATO));

        // 2. Gestisce la sezione calendario (GOOGLE è annidata dentro CALENDARIO, quindi va gestita prima)
        html = sostituisciSezione(html, "GOOGLE", sezione -> {
            if (googleUrl == null) {
                return "";
            }
            return sezione.replace("{{GOOGLE_URL}}", escapeHtml(googleUrl));
        });

        html = sostituisciSezione(html, "CALENDARIO", sezione -> conCalendario ? sezione : "");

        // 3. Ripete il blocco RIGA per ogni voce della tabella
        return sostituisciSezione(html, "RIGA", modelloRiga -> costruisciRigheHtml(modelloRiga, righeRiepilogo));
    }

    private static Map<String, String> preparaRigheRiepilogo(
        String titolo, String luogo, List<Prenotazione> prenotazioni) {

        Prenotazione prima = prenotazioni.get(0);
        Prenotazione ultima = prenotazioni.get(prenotazioni.size() - 1);
        String orario = prima.getOrarioInizio().format(FORMATO_ORA) + "–" + prima.getOrarioFine().format(FORMATO_ORA);

        Map<String, String> righe = new LinkedHashMap<>();
        righe.put("ATTIVITÀ", titolo);
        righe.put("AULA", luogo);

        if (prenotazioni.size() == 1) {
            String periodicita = prima.isRicorrente()
                    ? "singola occorrenza di una serie settimanale"
                    : "nessuna (prenotazione singola)";

            righe.put("GIORNO", prima.getData().format(FORMATO_DATA));
            righe.put("ORARIO", orario);
            righe.put("PERIODICITÀ", periodicita);
        } else {
            String giornoSettimana = prima.getData().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ITALIAN);
            String finoAl = ultima.getData().format(FORMATO_DATA_BREVE) + " (" + prenotazioni.size() + " occorrenze)";

            righe.put("ORARIO", orario);
            righe.put("PERIODICITÀ", "settimanale, ogni " + giornoSettimana);
            righe.put("DAL", prima.getData().format(FORMATO_DATA_BREVE));
            righe.put("AL", finoAl);
        }

        return righe;
    }

    private static String costruisciRigheHtml(String modelloRiga, Map<String, String> righeRiepilogo) {
        StringBuilder risultato = new StringBuilder();
        for (Map.Entry<String, String> voce : righeRiepilogo.entrySet()) {
            String rigaCompilata = modelloRiga
                    .replace("{{ETICHETTA}}", escapeHtml(voce.getKey()))
                    .replace("{{VALORE}}", escapeHtml(voce.getValue()));
            risultato.append(rigaCompilata);
        }
        return risultato.toString();
    }

    /**
     * @brief Legge il modello HTML delle e-mail dalle risorse del package.
     *
     * @return il contenuto del modello
     * @throws IllegalStateException se il modello non è presente
     * @throws UncheckedIOException  se il modello non può essere letto
     */
    private static String caricaModello() {
    InputStream flusso = NotificaMailService.class.getResourceAsStream(MODELLO_HTML);
    if (flusso == null) {
        throw new IllegalStateException("Modello " + MODELLO_HTML + " non trovato nelle risorse.");
    }

    StringBuilder contenuto = new StringBuilder();
    try (BufferedReader lettore = new BufferedReader(new InputStreamReader(flusso, StandardCharsets.UTF_8))) {
        String riga;
        while ((riga = lettore.readLine()) != null) { // Uniforma gli a-capo a '\n' (indipendentemente da Windows (\r\n)/ Linux & macOS (\n))
            contenuto.append(riga).append('\n');
        }
    } catch (IOException e) {
        throw new UncheckedIOException("Impossibile leggere il modello " + MODELLO_HTML, e);
    }

    return contenuto.toString();
}

    /**
     * @brief Sostituisce una sezione del modello, delimitata dai commenti
     * {@code <!-- nome -->} e {@code <!-- /nome -->}, con il risultato della
     * trasformazione del suo contenuto; i commenti delimitatori sono rimossi.
     *
     * @param html       testo del modello
     * @param nomeSezione       nome della sezione
     * @param trasformaContenuto  funzione che riceve il contenuto della sezione e restituisce il testo da inserire
     * @return il testo con la sezione sostituita
     * @throws IllegalStateException se la sezione non è presente nel modello
     */
    private static String sostituisciSezione(String html, String nomeSezione, UnaryOperator<String> trasformaContenuto) {
        String tagApertura = "<!-- " + nomeSezione + " -->\n";
        String tagChiusura = "<!-- /" + nomeSezione + " -->\n";

        int inizioApertura = html.indexOf(tagApertura);
        if (inizioApertura < 0) {
            throw new IllegalStateException("Sezione " + nomeSezione + " non trovata nel modello " + MODELLO_HTML + ".");
        }

        int inizioContenuto = inizioApertura + tagApertura.length();
        int inizioChiusura = html.indexOf(tagChiusura, inizioContenuto);
        if (inizioChiusura < 0) {
            throw new IllegalStateException("Chiusura sezione " + nomeSezione + " mancante nel modello " + MODELLO_HTML + ".");
        }

        int fineChiusura = inizioChiusura + tagChiusura.length();

        String testoPrima = html.substring(0, inizioApertura);
        String contenutoOriginale = html.substring(inizioContenuto, inizioChiusura);
        String testoDopo = html.substring(fineChiusura);

        String contenutoTrasformato = trasformaContenuto.apply(contenutoOriginale);
        return testoPrima + contenutoTrasformato + testoDopo;
    }

    /**
     * @brief Crea il collegamento per aggiungere l'evento a Google Calendar. Per una
     * serie l'evento si ripete ogni settimana per il numero di occorrenze.
     *
     * @param titolo   titolo dell'evento
     * @param luogo    luogo dell'evento
     * @param prenotazioni prenotazioni ordinate per data
     * @return il collegamento, oppure null se le occorrenze non sono a cadenza
     *         settimanale con lo stesso orario e non possono essere descritte da
     *         un solo evento ricorrente
     */
    private static String creaLinkGoogleCalendar(String titolo, String luogo, List<Prenotazione> prenotazioni) {
        if (!isSerieSettimanaleRegolare(prenotazioni)) {
            return null;
        }

        Prenotazione prima = prenotazioni.get(0);
        String inizio = FORMATO_UTC.format(LocalDateTime.of(prima.getData(), prima.getOrarioInizio()).atZone(FUSO_ORARIO));
        String fine = FORMATO_UTC.format(LocalDateTime.of(prima.getData(), prima.getOrarioFine()).atZone(FUSO_ORARIO));

        StringBuilder url = new StringBuilder("https://calendar.google.com/calendar/render?action=TEMPLATE");
        url.append("&text=").append(urlEncode(titolo));
        url.append("&dates=").append(urlEncode(inizio + "/" + fine));
        url.append("&details=").append(urlEncode("Prenotazione registrata con Aul-In"));
        url.append("&location=").append(urlEncode(luogo));

        if (prenotazioni.size() > 1) {
            String ricorrenza = "RRULE:FREQ=WEEKLY;COUNT=" + prenotazioni.size();
            url.append("&recur=").append(urlEncode(ricorrenza));
        }

        return url.toString();
    }

    private static boolean isSerieSettimanaleRegolare(List<Prenotazione> prenotazioni) {
        Prenotazione prima = prenotazioni.get(0);

        for (int i = 1; i < prenotazioni.size(); i++) {
            Prenotazione precedente = prenotazioni.get(i - 1);
            Prenotazione corrente = prenotazioni.get(i);

            boolean settimanaSuccessiva =   corrente.getData().equals(precedente.getData().plusWeeks(1));

            boolean stessoOrario =          corrente.getOrarioInizio().equals(prima.getOrarioInizio()) &&
                                            corrente.getOrarioFine().equals(prima.getOrarioFine());

            if (!settimanaSuccessiva || !stessoOrario) return false;

        }

        return true;
    }

    /**
     * @brief Crea il contenuto iCalendar con un evento per ogni prenotazione. L'UID
     * deriva dall'identificativo della prenotazione, così un calendario che
     * importa il file di una modifica aggiorna l'evento esistente.
     *
     * @param titolo   titolo degli eventi
     * @param luogo    luogo degli eventi
     * @param prenotazioni prenotazioni ordinate per data
     * @return il contenuto del file .ics
     */
    private static String creaIcs(String titolo, String luogo, List<Prenotazione> prenotazioni) {
        String oraCreazione = FORMATO_UTC.format(Instant.now());
        StringBuilder ics = new StringBuilder();

        // Intestazione del file calendario
        aggiungiRiga(ics, "BEGIN", "VCALENDAR");
        aggiungiRiga(ics, "VERSION", "2.0");
        aggiungiRiga(ics, "PRODID", "-//Aul-In//Booking System//IT");
        aggiungiRiga(ics, "CALSCALE", "GREGORIAN");
        aggiungiRiga(ics, "METHOD", "PUBLISH");

        // Un evento per ogni prenotazione
        for (Prenotazione p : prenotazioni) {
            String uid = escapeIcs("aulin-" + p.getId() + "@aulin");
            String inizio = FORMATO_UTC.format(LocalDateTime.of(p.getData(), p.getOrarioInizio()).atZone(FUSO_ORARIO));
            String fine = FORMATO_UTC.format(LocalDateTime.of(p.getData(), p.getOrarioFine()).atZone(FUSO_ORARIO));

            aggiungiRiga(ics, "BEGIN", "VEVENT");
            aggiungiRiga(ics, "UID", uid);
            aggiungiRiga(ics, "DTSTAMP", oraCreazione);
            aggiungiRiga(ics, "DTSTART", inizio);
            aggiungiRiga(ics, "DTEND", fine);
            aggiungiRiga(ics, "SUMMARY", escapeIcs(titolo));
            aggiungiRiga(ics, "DESCRIPTION", escapeIcs("Prenotazione registrata con Aul-In"));
            aggiungiRiga(ics, "LOCATION", escapeIcs(luogo));
            aggiungiRiga(ics, "STATUS", "CONFIRMED");
            aggiungiRiga(ics, "END", "VEVENT");
        }

        aggiungiRiga(ics, "END", "VCALENDAR");
        return ics.toString();
    }

    private static void aggiungiRiga(StringBuilder sb, String chiave, String valore) {
        sb.append(chiave).append(':').append(valore).append("\r\n");
    }

    /**
     * @param value testo da inserire in un campo iCalendar
     * @return il testo con i caratteri speciali protetti
     */
    private static String escapeIcs(String value) {
        return value.replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\r\n", "\\n")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    /**
     * @param value testo da inserire nel documento HTML
     * @return il testo con i caratteri speciali protetti
     */
    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    /**
     * @param value testo da inserire in un parametro di un indirizzo web
     * @return il testo codificato in UTF-8
     */
    private static String urlEncode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * @brief Imposta una proprietà solo se non è già presente.
     *
     * @param p      proprietà della sessione
     * @param chiave nome della proprietà
     * @param valore valore predefinito
     */
    private static void impostaSeAssente(Properties p, String chiave, String valore) {
        if (p.getProperty(chiave) == null) {
            p.setProperty(chiave, valore);
        }
    }

    /**
     * @brief Legge un parametro di configurazione dalle proprietà di sistema oppure,
     * se assente, dalla variabile d'ambiente indicata.
     *
     * @param systemProperty      nome della proprietà di sistema
     * @param environmentVariable nome della variabile d'ambiente
     * @return il valore, oppure null se non è configurato
     */
    private static String proprieta(String systemProperty, String environmentVariable) {
        String value = System.getProperty(systemProperty);
        if (isVuota(value)) {
            value = System.getenv(environmentVariable);
        }
        return isVuota(value) ? null : value;
    }

    /**
     * @brief Metodo per verificare se la stringa e vuota.
     *
     * @param value testo da controllare
     * @return true se il testo è null o contiene solo spazi
     */
    private static boolean isVuota(String value) {
        return value == null || value.trim().isEmpty();
    }
}