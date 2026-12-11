package it.unisa.diem.softeng.aulin.storage;

import static org.junit.Assert.*;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Docente;
import it.unisa.diem.softeng.aulin.model.Edificio;
import it.unisa.diem.softeng.aulin.model.Impostazioni;
import it.unisa.diem.softeng.aulin.model.ModalitaVisualizzazione;
import it.unisa.diem.softeng.aulin.model.Prenotazione;
import it.unisa.diem.softeng.aulin.model.TipoAttivita;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class ArchivioFileTest {

    private static final LocalDate LUNEDI = LocalDate.of(2026, 11, 16);
    private static final LocalDate MARTEDI = LocalDate.of(2026, 11, 17);
    private static final LocalTime NOVE = LocalTime.of(9, 0);
    private static final LocalTime UNDICI = LocalTime.of(11, 0);

    //cartella temporanea creata prima di ogni test e cancellata alla fine
    @Rule
    public TemporaryFolder cartella = new TemporaryFolder();

    private Path fileArchivio;
    private Path fileImpostazioni;
    private ArchivioFile archivio;

    private Edificio f4;
    private Aula a1;
    private Docente rossi;
    private Prenotazione singola;
    private Prenotazione serie1;
    private Prenotazione serie2;

    @Before
    public void setUp(){
        fileArchivio = cartella.getRoot().toPath().resolve("archivio.json");
        fileImpostazioni = cartella.getRoot().toPath().resolve("impostazioni.json");
        archivio = new ArchivioFile(fileArchivio, fileImpostazioni);

        f4 = new Edificio("Edificio F4");
        a1 = new Aula("A1", "Aula Alfa", f4, "1", 60);
        rossi = new Docente("mario.rossi@unisa.it", "Mario", "Rossi");
        singola = new Prenotazione(a1, rossi, TipoAttivita.LEZIONE, "Ingegneria del Software", LUNEDI, NOVE, UNDICI);
        serie1 = new Prenotazione(a1, rossi, TipoAttivita.LEZIONE, "Basi di Dati", MARTEDI, NOVE, UNDICI, "serie-bd");
        serie2 = new Prenotazione(a1, rossi, TipoAttivita.LEZIONE, "Basi di Dati", MARTEDI.plusWeeks(1), NOVE, UNDICI, "serie-bd");
    }

    /** Inserisce nell'archivio un edificio, un'aula, un docente e tre prenotazioni (una singola e una serie di due). */
    private void popola(){
        archivio.setEdifici(Collections.singletonList(f4));
        archivio.setAule(Collections.singletonList(a1));
        archivio.setDocenti(Collections.singletonList(rossi));
        archivio.setPrenotazioni(Arrays.asList(singola, serie1, serie2));
    }

    /** Scrive un file di testo nella cartella temporanea, usato per preparare file validi o danneggiati. */
    private Path scrivi(String nome, String contenuto) throws IOException {
        Path file = cartella.getRoot().toPath().resolve(nome);
        Files.write(file, contenuto.getBytes(StandardCharsets.UTF_8));
        return file;
    }

    // ---------------- Costruttore ----------------

    @Test
    public void testArchivioFile1(){
        //archivio appena creato: liste vuote e impostazioni predefinite, nessun file scritto
        assertTrue(archivio.getEdifici().isEmpty());
        assertTrue(archivio.getAule().isEmpty());
        assertTrue(archivio.getDocenti().isEmpty());
        assertTrue(archivio.getPrenotazioni().isEmpty());
        assertTrue(archivio.getImpostazioni().isNotificheAttive());
        assertEquals(ModalitaVisualizzazione.NORMALE, archivio.getImpostazioni().getModalitaVisualizzazione());
        assertFalse(Files.exists(fileArchivio));
    }

    @Test(expected = AssertionError.class)
    public void testArchivioFile2(){
        new ArchivioFile(null, fileImpostazioni);
    }

    @Test(expected = AssertionError.class)
    public void testArchivioFile3(){
        new ArchivioFile(fileArchivio, null);
    }

    // ---------------- Getter e setter delle liste ----------------

    @Test
    public void testSetEdifici1(){
        //l'archivio conserva una copia: modificare la lista originale non lo altera
        List<Edificio> edifici = new ArrayList<>(Collections.singletonList(f4));
        archivio.setEdifici(edifici);
        edifici.add(new Edificio("Edificio E2"));
        assertEquals(1, archivio.getEdifici().size());
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testGetEdifici1(){
        archivio.getEdifici().add(f4);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testGetAule1(){
        archivio.getAule().add(a1);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testGetDocenti1(){
        archivio.getDocenti().add(rossi);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testGetPrenotazioni1(){
        archivio.getPrenotazioni().add(singola);
    }

    @Test(expected = AssertionError.class)
    public void testSetDocenti1(){
        archivio.setDocenti(null);
    }

    @Test(expected = AssertionError.class)
    public void testSetPrenotazioni1(){
        archivio.setPrenotazioni(null);
    }

    @Test
    public void testSetPrenotazioni2(){
        //sostituendo le prenotazioni gli indici vengono ricostruiti
        popola();
        archivio.setPrenotazioni(Collections.singletonList(singola));
        assertFalse(archivio.getPrenotazionePerId(serie1.getId()).isPresent());
        assertTrue(archivio.getPrenotazioniPerSerie("serie-bd").isEmpty());
        assertTrue(archivio.getPrenotazioniPerData(MARTEDI).isEmpty());
    }

    // ---------------- getPrenotazionePerId ----------------

    @Test
    public void testGetPrenotazionePerId1(){
        popola();
        Optional<Prenotazione> trovata = archivio.getPrenotazionePerId(serie1.getId());
        assertTrue(trovata.isPresent());
        assertSame(serie1, trovata.get());
    }

    @Test
    public void testGetPrenotazionePerId2(){
        popola();
        assertFalse(archivio.getPrenotazionePerId("id-inesistente").isPresent());
    }

    @Test
    public void testGetPrenotazionePerId3(){
        popola();
        assertFalse(archivio.getPrenotazionePerId(null).isPresent());
    }

    // ---------------- getPrenotazioniPerData ----------------

    @Test
    public void testGetPrenotazioniPerData1(){
        popola();
        assertEquals(Collections.singletonList(singola), archivio.getPrenotazioniPerData(LUNEDI));
    }

    @Test
    public void testGetPrenotazioniPerData2(){
        //giorno senza prenotazioni e data null restituiscono una lista vuota
        popola();
        assertTrue(archivio.getPrenotazioniPerData(LUNEDI.minusDays(1)).isEmpty());
        assertTrue(archivio.getPrenotazioniPerData(null).isEmpty());
    }

    // ---------------- getPrenotazioniPerPeriodo ----------------

    @Test
    public void testGetPrenotazioniPerPeriodo1(){
        //gli estremi dell'intervallo sono inclusi
        popola();
        List<Prenotazione> risultato = archivio.getPrenotazioniPerPeriodo(LUNEDI, MARTEDI);
        assertEquals(2, risultato.size());
        assertTrue(risultato.contains(singola));
        assertTrue(risultato.contains(serie1));
    }

    @Test
    public void testGetPrenotazioniPerPeriodo2(){
        popola();
        assertEquals(3, archivio.getPrenotazioniPerPeriodo(LUNEDI, MARTEDI.plusWeeks(1)).size());
    }

    @Test
    public void testGetPrenotazioniPerPeriodo3(){
        //intervallo invertito o incompleto: nessun risultato
        popola();
        assertTrue(archivio.getPrenotazioniPerPeriodo(MARTEDI, LUNEDI).isEmpty());
        assertTrue(archivio.getPrenotazioniPerPeriodo(null, MARTEDI).isEmpty());
        assertTrue(archivio.getPrenotazioniPerPeriodo(LUNEDI, null).isEmpty());
    }

    // ---------------- getPrenotazioniPerSerie ----------------

    @Test
    public void testGetPrenotazioniPerSerie1(){
        popola();
        List<Prenotazione> serie = archivio.getPrenotazioniPerSerie("serie-bd");
        assertEquals(2, serie.size());
        assertTrue(serie.contains(serie1));
        assertTrue(serie.contains(serie2));
        assertFalse(serie.contains(singola));
    }

    @Test
    public void testGetPrenotazioniPerSerie2(){
        popola();
        assertTrue(archivio.getPrenotazioniPerSerie("serie-inesistente").isEmpty());
        assertTrue(archivio.getPrenotazioniPerSerie("   ").isEmpty());
        assertTrue(archivio.getPrenotazioniPerSerie(null).isEmpty());
    }

    // ---------------- getImpostazioni / setImpostazioni ----------------

    @Test
    public void testSetImpostazioni1(){
        Impostazioni nuove = new Impostazioni(false, ModalitaVisualizzazione.EYE_REST);
        archivio.setImpostazioni(nuove);
        assertSame(nuove, archivio.getImpostazioni());
    }

    @Test(expected = AssertionError.class)
    public void testSetImpostazioni2(){
        archivio.setImpostazioni(null);
    }

    // ---------------- salva / carica ----------------

    @Test
    public void testCarica1() throws ArchivioException {
        //primo avvio: nessun file, archivio vuoto e file creati con i valori predefiniti
        archivio.carica();

        assertTrue(archivio.getEdifici().isEmpty());
        assertTrue(archivio.getPrenotazioni().isEmpty());
        assertEquals(ModalitaVisualizzazione.NORMALE, archivio.getImpostazioni().getModalitaVisualizzazione());
        assertTrue(Files.exists(fileArchivio));
        assertTrue(Files.exists(fileImpostazioni));
    }

    @Test
    public void testCarica2() throws ArchivioException {
        //i dati salvati vengono riletti identici da un nuovo archivio sugli stessi file
        popola();
        archivio.salva();

        ArchivioFile riletto = new ArchivioFile(fileArchivio, fileImpostazioni);
        riletto.carica();

        assertEquals(Collections.singletonList(f4), riletto.getEdifici());
        assertEquals(Collections.singletonList(a1), riletto.getAule());
        assertEquals(Collections.singletonList(rossi), riletto.getDocenti());
        assertEquals(3, riletto.getPrenotazioni().size());

        //si controllano i campi che nel file cambiano tipo: numeri, enum, date, orari e serie
        assertEquals(60, riletto.getAule().get(0).getCapienza());

        Prenotazione letta = riletto.getPrenotazionePerId(serie1.getId()).get();
        assertEquals(TipoAttivita.LEZIONE, letta.getTipologia());
        assertEquals(MARTEDI, letta.getData());
        assertEquals(NOVE, letta.getOrarioInizio());
        assertEquals(UNDICI, letta.getOrarioFine());
        assertEquals("serie-bd", letta.getIdSerie());
        assertNull(riletto.getPrenotazionePerId(singola.getId()).get().getIdSerie());
    }

    @Test
    public void testCarica3() throws ArchivioException {
        //dopo il caricamento i riferimenti puntano alle istanze dell'archivio, non a copie
        popola();
        archivio.salva();

        ArchivioFile riletto = new ArchivioFile(fileArchivio, fileImpostazioni);
        riletto.carica();

        Prenotazione letta = riletto.getPrenotazionePerId(singola.getId()).get();
        assertSame(riletto.getAule().get(0), letta.getAula());
        assertSame(riletto.getDocenti().get(0), letta.getDocente());
        assertSame(riletto.getEdifici().get(0), riletto.getAule().get(0).getEdificio());
        assertEquals(2, riletto.getPrenotazioniPerSerie("serie-bd").size());
    }

    @Test
    public void testCarica4() throws ArchivioException {
        archivio.setImpostazioni(new Impostazioni(false, ModalitaVisualizzazione.HIGH_CONTRAST));
        archivio.salvaImpostazioni();

        ArchivioFile riletto = new ArchivioFile(fileArchivio, fileImpostazioni);
        riletto.carica();

        assertFalse(riletto.getImpostazioni().isNotificheAttive());
        assertEquals(ModalitaVisualizzazione.HIGH_CONTRAST, riletto.getImpostazioni().getModalitaVisualizzazione());
    }

    @Test
    public void testCarica5() throws IOException {
        //file non JSON: viene segnalato, il file resta com'era e l'archivio in memoria non cambia
        scrivi("archivio.json", "questo non è JSON {");
        popola();

        try {
            archivio.carica();
            fail("Attesa ArchivioException");
        } catch (ArchivioException ex) {
            assertEquals("questo non è JSON {", new String(Files.readAllBytes(fileArchivio), StandardCharsets.UTF_8));
            assertEquals(3, archivio.getPrenotazioni().size());
        }
    }

    @Test(expected = ArchivioException.class)
    public void testCarica6() throws IOException, ArchivioException {
        //manca la sezione delle prenotazioni
        scrivi("archivio.json", "{\"versione\":1,\"edifici\":[],\"aule\":[],\"docenti\":[]}");
        archivio.carica();
    }

    @Test(expected = ArchivioException.class)
    public void testCarica7() throws IOException, ArchivioException {
        //lo stesso edificio compare due volte (il confronto ignora le maiuscole)
        scrivi("archivio.json", "{\"versione\":1,\"edifici\":[{\"nome\":\"Edificio F4\"},{\"nome\":\"edificio f4\"}],"
                + "\"aule\":[],\"docenti\":[],\"prenotazioni\":[]}");
        archivio.carica();
    }

    @Test(expected = ArchivioException.class)
    public void testCarica8() throws IOException, ArchivioException {
        //l'aula fa riferimento a un edificio che non esiste
        scrivi("archivio.json", "{\"versione\":1,\"edifici\":[],\"docenti\":[],\"prenotazioni\":[],"
                + "\"aule\":[{\"codice\":\"A1\",\"nome\":\"Aula Alfa\",\"edificio\":\"Edificio F4\",\"piano\":\"1\",\"capienza\":60}]}");
        archivio.carica();
    }

    @Test(expected = ArchivioException.class)
    public void testCarica9() throws IOException, ArchivioException {
        //capienza scritta come testo invece che come numero intero
        scrivi("archivio.json", "{\"versione\":1,\"edifici\":[{\"nome\":\"Edificio F4\"}],\"docenti\":[],\"prenotazioni\":[],"
                + "\"aule\":[{\"codice\":\"A1\",\"nome\":\"Aula Alfa\",\"edificio\":\"Edificio F4\",\"piano\":\"1\",\"capienza\":\"60\"}]}");
        archivio.carica();
    }

    @Test(expected = ArchivioException.class)
    public void testCarica10() throws ArchivioException {
        //due prenotazioni nella stessa aula e nella stessa fascia oraria
        Prenotazione sovrapposta = new Prenotazione(a1, rossi, TipoAttivita.ESAME, "Analisi", LUNEDI,
                LocalTime.of(10, 0), LocalTime.of(12, 0));
        popola();
        archivio.setPrenotazioni(Arrays.asList(singola, sovrapposta));
        archivio.salva();

        new ArchivioFile(fileArchivio, fileImpostazioni).carica();
    }

    @Test
    public void testCarica11() throws IOException {
        //impostazioni con una modalità di visualizzazione sconosciuta
        scrivi("impostazioni.json", "{\"versione\":1,\"notificheAttive\":true,\"modalitaVisualizzazione\":\"SCURO\"}");

        try {
            archivio.carica();
            fail("Attesa ArchivioException");
        } catch (ArchivioException ex) {
            assertEquals(ModalitaVisualizzazione.NORMALE, archivio.getImpostazioni().getModalitaVisualizzazione());
            assertFalse(Files.exists(fileArchivio));
        }
    }

    @Test(expected = ArchivioException.class)
    public void testCarica12() throws IOException, ArchivioException {
        //file delle impostazioni vuoto
        scrivi("impostazioni.json", "");
        archivio.carica();
    }

    @Test
    public void testSalva1() throws IOException {
        //il file di destinazione è occupato da una cartella non vuota: la scrittura fallisce
        Files.createDirectories(fileArchivio.resolve("contenuto"));
        popola();

        try {
            archivio.salva();
            fail("Attesa ArchivioException");
        } catch (ArchivioException ex) {
            assertTrue(Files.isDirectory(fileArchivio));
        }
    }

    @Test
    public void testSalva2() throws ArchivioException {
        //la cartella dei dati viene creata se manca e non restano file temporanei
        Path sottocartella = cartella.getRoot().toPath().resolve("aulin");
        ArchivioFile nuovo = new ArchivioFile(sottocartella.resolve("archivio.json"), sottocartella.resolve("impostazioni.json"));

        nuovo.salva();

        assertTrue(Files.exists(sottocartella.resolve("archivio.json")));
        assertFalse(Files.exists(sottocartella.resolve("archivio.json.tmp")));
    }

    // ---------------- creaBackup ----------------

    @Test
    public void testCreaBackup1() throws ArchivioException {
        popola();
        Path backup = cartella.getRoot().toPath().resolve("backup").resolve("copia.json");

        archivio.creaBackup(backup);

        assertTrue(Files.exists(backup));
        assertFalse(Files.exists(fileArchivio));    //il backup non tocca il file dell'archivio
    }

    @Test(expected = AssertionError.class)
    public void testCreaBackup2() throws ArchivioException {
        archivio.creaBackup(null);
    }

    // ---------------- importaDaFile ----------------

    @Test
    public void testImportaDaFile1() throws ArchivioException {
        //i dati del backup sostituiscono quelli correnti e vengono salvati subito
        popola();
        Path backup = cartella.getRoot().toPath().resolve("copia.json");
        archivio.creaBackup(backup);

        ArchivioFile altro = new ArchivioFile(cartella.getRoot().toPath().resolve("altro.json"), fileImpostazioni);
        altro.importaDaFile(backup);

        assertEquals(1, altro.getEdifici().size());
        assertEquals(3, altro.getPrenotazioni().size());
        assertEquals(2, altro.getPrenotazioniPerSerie("serie-bd").size());

        ArchivioFile riletto = new ArchivioFile(cartella.getRoot().toPath().resolve("altro.json"), fileImpostazioni);
        riletto.carica();
        assertEquals(3, riletto.getPrenotazioni().size());
    }

    @Test
    public void testImportaDaFile2() throws IOException {
        //file danneggiato: l'archivio corrente resta invariato
        popola();
        Path danneggiato = scrivi("danneggiato.json", "[1, 2, 3]");

        try {
            archivio.importaDaFile(danneggiato);
            fail("Attesa ArchivioException");
        } catch (ArchivioException ex) {
            assertEquals(1, archivio.getEdifici().size());
            assertEquals(3, archivio.getPrenotazioni().size());
            assertFalse(Files.exists(fileArchivio));
        }
    }

    @Test(expected = ArchivioException.class)
    public void testImportaDaFile3() throws ArchivioException {
        archivio.importaDaFile(cartella.getRoot().toPath().resolve("inesistente.json"));
    }

    @Test(expected = AssertionError.class)
    public void testImportaDaFile4() throws ArchivioException {
        archivio.importaDaFile(null);
    }
}