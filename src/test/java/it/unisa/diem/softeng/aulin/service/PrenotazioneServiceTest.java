package it.unisa.diem.softeng.aulin.service;

import static org.junit.Assert.*;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Docente;
import it.unisa.diem.softeng.aulin.model.Edificio;
import it.unisa.diem.softeng.aulin.model.Prenotazione;
import it.unisa.diem.softeng.aulin.model.TipoAttivita;
import it.unisa.diem.softeng.aulin.model.ValidazioneException;
import it.unisa.diem.softeng.aulin.storage.ArchivioException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

public class PrenotazioneServiceTest {

    /** Lunedì della prossima settimana: sempre successivo a oggi, così le date non risultano passate. */
    private static final LocalDate LUNEDI =
            LocalDate.now().plusWeeks(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    private static final LocalDate IERI = LocalDate.now().minusDays(1);
    private static final LocalTime NOVE = LocalTime.of(9, 0);
    private static final LocalTime DIECI = LocalTime.of(10, 0);
    private static final LocalTime UNDICI = LocalTime.of(11, 0);
    private static final LocalTime DODICI = LocalTime.of(12, 0);

    private ArchivioMemoria archivio;
    private NotificaDiProva notifiche;
    private PrenotazioneService service;

    private Aula a1;
    private Aula b2;
    private Docente bianchi;
    private Docente verdi;

    @Before
    public void setUp(){
        Edificio f4 = new Edificio("Edificio F4");
        a1 = new Aula("A1", "Aula Alfa", f4, "1", 60);
        b2 = new Aula("B2", "Aula Beta", f4, "1", 90);
        bianchi = new Docente("laura.bianchi@unisa.it", "Laura", "Bianchi");
        verdi = new Docente("marco.verdi@unisa.it", "Marco", "Verdi");

        archivio = new ArchivioMemoria();
        archivio.setEdifici(Collections.singletonList(f4));
        archivio.setAule(Arrays.asList(a1, b2));
        archivio.setDocenti(Arrays.asList(bianchi, verdi));
        notifiche = new NotificaDiProva();
        service = new PrenotazioneService(archivio, notifiche);
    }

    /** Inserisce direttamente in archivio una prenotazione singola, senza passare dal servizio. */
    private Prenotazione aggiungi(String id, Aula aula, Docente docente, LocalDate data,
                                  LocalTime inizio, LocalTime fine){
        Prenotazione p = new Prenotazione(id, aula, docente, TipoAttivita.LEZIONE, "Ingegneria del Software",
                data, inizio, fine);
        List<Prenotazione> elenco = new ArrayList<>(archivio.getPrenotazioni());
        elenco.add(p);
        archivio.setPrenotazioni(elenco);
        return p;
    }

    /**
     * Inserisce direttamente in archivio la serie "s1": quattro occorrenze settimanali (o1..o4)
     * da LUNEDI, in A1 con Bianchi dalle 9 alle 11.
     */
    private void aggiungiSerie(){
        List<Prenotazione> elenco = new ArrayList<>(archivio.getPrenotazioni());
        for (int i = 0; i < 4; i++) {
            elenco.add(new Prenotazione("o" + (i + 1), a1, bianchi, TipoAttivita.LEZIONE, "Ingegneria del Software",
                    LUNEDI.plusWeeks(i), NOVE, UNDICI, "s1"));
        }
        archivio.setPrenotazioni(elenco);
    }

    /** Restituisce la prenotazione con l'id indicato, cercandola nell'archivio. */
    private Prenotazione cerca(String id){
        return archivio.getPrenotazionePerId(id).orElse(null);
    }

    // ---------------- Costruttore ----------------

    @Test(expected = AssertionError.class)
    public void testPrenotazioneService1(){
        //le asserzioni sono attive nei test eseguiti con Maven
        new PrenotazioneService(null, notifiche);
    }

    @Test(expected = AssertionError.class)
    public void testPrenotazioneService2(){
        new PrenotazioneService(archivio, null);
    }

    // ---------------- creaPrenotazioneSingola ----------------

    @Test
    public void testCreaPrenotazioneSingola1() throws Exception {
        EsitoInvio esito = service.creaPrenotazioneSingola("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE,
                "Ingegneria del Software", LUNEDI, NOVE, UNDICI);
        assertEquals(EsitoInvio.INVIATO, esito);
        assertEquals(1, archivio.getPrenotazioni().size());
        assertEquals(1, archivio.salvataggi);

        Prenotazione p = archivio.getPrenotazioni().get(0);
        assertSame(a1, p.getAula());
        assertSame(bianchi, p.getDocente());
        assertEquals(TipoAttivita.LEZIONE, p.getTipologia());
        assertEquals("Ingegneria del Software", p.getDenominazione());
        assertEquals(LUNEDI, p.getData());
        assertEquals(NOVE, p.getOrarioInizio());
        assertEquals(UNDICI, p.getOrarioFine());
        assertFalse(p.isRicorrente());
    }

    @Test
    public void testCreaPrenotazioneSingola2() throws Exception {
        //viene inviata una sola notifica di conferma, con la prenotazione creata
        service.creaPrenotazioneSingola("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS", LUNEDI, NOVE, UNDICI);
        assertEquals(1, notifiche.conferme);
        assertEquals(archivio.getPrenotazioni(), notifiche.ultimeNotificate);
    }

    @Test
    public void testCreaPrenotazioneSingola3() throws Exception {
        //codice e e-mail sono riconosciuti senza distinzione tra maiuscole e minuscole e senza spazi esterni
        service.creaPrenotazioneSingola(" a1 ", " LAURA.Bianchi@UNISA.it ", TipoAttivita.LEZIONE, "IS",
                LUNEDI, NOVE, UNDICI);
        Prenotazione p = archivio.getPrenotazioni().get(0);
        assertSame(a1, p.getAula());
        assertSame(bianchi, p.getDocente());
    }

    @Test
    public void testCreaPrenotazioneSingola4() throws Exception {
        //se la notifica non viene recapitata la prenotazione resta comunque salvata
        notifiche.esito = EsitoInvio.FALLITO;
        EsitoInvio esito = service.creaPrenotazioneSingola("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE,
                "IS", LUNEDI, NOVE, UNDICI);
        assertEquals(EsitoInvio.FALLITO, esito);
        assertEquals(1, archivio.getPrenotazioni().size());
    }

    @Test
    public void testCreaPrenotazioneSingola5() throws Exception {
        //la data odierna è ammessa
        service.creaPrenotazioneSingola("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                LocalDate.now(), NOVE, UNDICI);
        assertEquals(1, archivio.getPrenotazioni().size());
    }

    @Test
    public void testCreaPrenotazioneSingola6() throws Exception {
        //stessa fascia, ma aula e docente diversi: nessun conflitto
        service.creaPrenotazioneSingola("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS", LUNEDI, NOVE, UNDICI);
        service.creaPrenotazioneSingola("B2", "marco.verdi@unisa.it", TipoAttivita.ESAME, "BD", LUNEDI, NOVE, UNDICI);
        assertEquals(2, archivio.getPrenotazioni().size());
    }

    @Test
    public void testCreaPrenotazioneSingola7() throws Exception {
        //fasce contigue nella stessa aula: la fine dell'una coincide con l'inizio dell'altra
        service.creaPrenotazioneSingola("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS", LUNEDI, NOVE, UNDICI);
        service.creaPrenotazioneSingola("A1", "marco.verdi@unisa.it", TipoAttivita.ESAME, "BD", LUNEDI, UNDICI, DODICI);
        assertEquals(2, archivio.getPrenotazioni().size());
    }

    @Test
    public void testCreaPrenotazioneSingola8() throws Exception {
        //stessa aula, fasce sovrapposte: la prenotazione è rifiutata e l'archivio non cambia
        Prenotazione esistente = aggiungi("p1", a1, bianchi, LUNEDI, NOVE, UNDICI);
        try {
            service.creaPrenotazioneSingola("A1", "marco.verdi@unisa.it", TipoAttivita.ESAME, "BD", LUNEDI, DIECI, DODICI);
            fail();
        } catch (SovrapposizioneException e) {
            assertEquals(Collections.singletonList(esistente), e.getConflitti());
        }
        assertEquals(1, archivio.getPrenotazioni().size());
        assertEquals(0, archivio.salvataggi);
        assertEquals(0, notifiche.conferme);
    }

    @Test
    public void testCreaPrenotazioneSingola9() throws Exception {
        //stesso docente in un'altra aula, fasce sovrapposte
        Prenotazione esistente = aggiungi("p1", a1, bianchi, LUNEDI, NOVE, UNDICI);
        try {
            service.creaPrenotazioneSingola("B2", "laura.bianchi@unisa.it", TipoAttivita.ESAME, "BD", LUNEDI, DIECI, DODICI);
            fail();
        } catch (SovrapposizioneException e) {
            assertEquals(Collections.singletonList(esistente), e.getConflitti());
        }
    }

    @Test
    public void testCreaPrenotazioneSingola10() throws Exception {
        //una prenotazione in conflitto sia per aula sia per docente è segnalata una sola volta
        aggiungi("p1", a1, bianchi, LUNEDI, NOVE, UNDICI);
        try {
            service.creaPrenotazioneSingola("A1", "laura.bianchi@unisa.it", TipoAttivita.ESAME, "BD", LUNEDI, DIECI, DODICI);
            fail();
        } catch (SovrapposizioneException e) {
            assertEquals(1, e.getConflitti().size());
        }
    }

    @Test
    public void testCreaPrenotazioneSingola11() throws Exception {
        //due prenotazioni diverse in conflitto, una per l'aula e una per il docente: sono segnalate entrambe
        Prenotazione perAula = aggiungi("p1", a1, verdi, LUNEDI, NOVE, UNDICI);
        Prenotazione perDocente = aggiungi("p2", b2, bianchi, LUNEDI, DIECI, DODICI);
        try {
            service.creaPrenotazioneSingola("A1", "laura.bianchi@unisa.it", TipoAttivita.ESAME, "BD", LUNEDI, DIECI, UNDICI);
            fail();
        } catch (SovrapposizioneException e) {
            assertEquals(2, e.getConflitti().size());
            assertTrue(e.getConflitti().contains(perAula));
            assertTrue(e.getConflitti().contains(perDocente));
        }
    }

    @Test
    public void testCreaPrenotazioneSingola12() throws Exception {
        //il campo segnalato permette all'interfaccia di evidenziare il controllo giusto
        try {
            service.creaPrenotazioneSingola(null, "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS", LUNEDI, NOVE, UNDICI);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("aula", e.getCampo());
        }
        try {
            service.creaPrenotazioneSingola("Z9", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS", LUNEDI, NOVE, UNDICI);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("aula", e.getCampo());
        }
        assertTrue(archivio.getPrenotazioni().isEmpty());
    }

    @Test
    public void testCreaPrenotazioneSingola13() throws Exception {
        try {
            service.creaPrenotazioneSingola("A1", null, TipoAttivita.LEZIONE, "IS", LUNEDI, NOVE, UNDICI);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("docente", e.getCampo());
        }
        try {
            service.creaPrenotazioneSingola("A1", "sconosciuto@unisa.it", TipoAttivita.LEZIONE, "IS", LUNEDI, NOVE, UNDICI);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("docente", e.getCampo());
        }
        assertTrue(archivio.getPrenotazioni().isEmpty());
    }

    @Test
    public void testCreaPrenotazioneSingola14() throws Exception {
        try {
            service.creaPrenotazioneSingola("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS", null, NOVE, UNDICI);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("data", e.getCampo());
        }
        try {
            service.creaPrenotazioneSingola("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS", IERI, NOVE, UNDICI);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("data", e.getCampo());
        }
        assertTrue(archivio.getPrenotazioni().isEmpty());
    }

    @Test(expected = ValidazioneException.class)
    public void testCreaPrenotazioneSingola15() throws Exception {
        //le invarianti della prenotazione sono verificate da Prenotazione: ora di fine precedente all'inizio
        service.creaPrenotazioneSingola("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS", LUNEDI, UNDICI, NOVE);
    }

    @Test
    public void testCreaPrenotazioneSingola16() throws Exception {
        //salvataggio non riuscito: l'archivio torna allo stato precedente e nessuna notifica è inviata
        archivio.salvataggioFallisce = true;
        try {
            service.creaPrenotazioneSingola("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS", LUNEDI, NOVE, UNDICI);
            fail();
        } catch (ArchivioException e) {
            assertTrue(archivio.getPrenotazioni().isEmpty());
            assertEquals(0, notifiche.conferme);
        }
    }

    // ---------------- creaPrenotazioneRicorrente ----------------

    @Test
    public void testCreaPrenotazioneRicorrente1() throws Exception {
        EsitoInvio esito = service.creaPrenotazioneRicorrente("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE,
                "IS", LUNEDI, LUNEDI.plusWeeks(3), NOVE, UNDICI);
        assertEquals(EsitoInvio.INVIATO, esito);
        List<Prenotazione> serie = archivio.getPrenotazioni();
        assertEquals(4, serie.size());
        String idSerie = serie.get(0).getIdSerie();
        assertNotNull(idSerie);
        for (int i = 0; i < 4; i++) {
            assertEquals(LUNEDI.plusWeeks(i), serie.get(i).getData());
            assertEquals(idSerie, serie.get(i).getIdSerie());
            assertTrue(serie.get(i).isRicorrente());
        }
    }

    @Test
    public void testCreaPrenotazioneRicorrente2() throws Exception {
        //tutta la serie viene salvata con un solo salvataggio e notificata con una sola notifica riepilogativa
        service.creaPrenotazioneRicorrente("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                LUNEDI, LUNEDI.plusWeeks(3), NOVE, UNDICI);
        assertEquals(1, archivio.salvataggi);
        assertEquals(1, notifiche.conferme);
        assertEquals(4, notifiche.ultimeNotificate.size());
    }

    @Test
    public void testCreaPrenotazioneRicorrente3() throws Exception {
        //la data di termine è inclusa e non deve cadere necessariamente nello stesso giorno della settimana
        service.creaPrenotazioneRicorrente("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                LUNEDI, LUNEDI.plusDays(20), NOVE, UNDICI);
        assertEquals(3, archivio.getPrenotazioni().size());
    }

    @Test
    public void testCreaPrenotazioneRicorrente4() throws Exception {
        //data di termine uguale alla data di inizio: una sola occorrenza, comunque parte di una serie
        service.creaPrenotazioneRicorrente("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                LUNEDI, LUNEDI, NOVE, UNDICI);
        assertEquals(1, archivio.getPrenotazioni().size());
        assertTrue(archivio.getPrenotazioni().get(0).isRicorrente());
    }

    @Test
    public void testCreaPrenotazioneRicorrente5() throws Exception {
        //due serie distinte hanno identificativi di serie diversi
        service.creaPrenotazioneRicorrente("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                LUNEDI, LUNEDI, NOVE, UNDICI);
        service.creaPrenotazioneRicorrente("B2", "marco.verdi@unisa.it", TipoAttivita.LEZIONE, "BD",
                LUNEDI, LUNEDI, NOVE, UNDICI);
        assertNotEquals(archivio.getPrenotazioni().get(0).getIdSerie(), archivio.getPrenotazioni().get(1).getIdSerie());
    }

    @Test
    public void testCreaPrenotazioneRicorrente6() throws Exception {
        try {
            service.creaPrenotazioneRicorrente("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                    LUNEDI, null, NOVE, UNDICI);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("dataFine", e.getCampo());
        }
        try {
            service.creaPrenotazioneRicorrente("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                    LUNEDI, LUNEDI.minusDays(1), NOVE, UNDICI);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("dataFine", e.getCampo());
        }
        assertTrue(archivio.getPrenotazioni().isEmpty());
    }

    @Test
    public void testCreaPrenotazioneRicorrente7() throws Exception {
        try {
            service.creaPrenotazioneRicorrente("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                    IERI, LUNEDI, NOVE, UNDICI);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("data", e.getCampo());
        }
        assertTrue(archivio.getPrenotazioni().isEmpty());
    }

    @Test
    public void testCreaPrenotazioneRicorrente8() throws Exception {
        //una sola occorrenza in conflitto fa rifiutare l'intera serie
        Prenotazione esistente = aggiungi("p1", a1, verdi, LUNEDI.plusWeeks(2), DIECI, DODICI);
        try {
            service.creaPrenotazioneRicorrente("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                    LUNEDI, LUNEDI.plusWeeks(3), NOVE, UNDICI);
            fail();
        } catch (SovrapposizioneException e) {
            assertEquals(Collections.singletonList(esistente), e.getConflitti());
        }
        assertEquals(Collections.singletonList(esistente), archivio.getPrenotazioni());
        assertEquals(0, notifiche.conferme);
    }

    @Test
    public void testCreaPrenotazioneRicorrente9() throws Exception {
        archivio.salvataggioFallisce = true;
        try {
            service.creaPrenotazioneRicorrente("A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                    LUNEDI, LUNEDI.plusWeeks(3), NOVE, UNDICI);
            fail();
        } catch (ArchivioException e) {
            assertTrue(archivio.getPrenotazioni().isEmpty());
            assertEquals(0, notifiche.conferme);
        }
    }

    // ---------------- modificaSingolaOccorrenza ----------------

    @Test
    public void testModificaSingolaOccorrenza1() throws Exception {
        Prenotazione p = aggiungi("p1", a1, bianchi, LUNEDI, NOVE, UNDICI);
        LocalDate nuovaData = LUNEDI.plusDays(1);
        EsitoInvio esito = service.modificaSingolaOccorrenza("p1", "B2", "marco.verdi@unisa.it", TipoAttivita.ESAME,
                "Basi di Dati", nuovaData, DIECI, DODICI);
        assertEquals(EsitoInvio.INVIATO, esito);
        assertSame(p, cerca("p1"));     //viene aggiornato lo stesso oggetto, con lo stesso id
        assertSame(b2, p.getAula());
        assertSame(verdi, p.getDocente());
        assertEquals(TipoAttivita.ESAME, p.getTipologia());
        assertEquals("Basi di Dati", p.getDenominazione());
        assertEquals(nuovaData, p.getData());
        assertEquals(DIECI, p.getOrarioInizio());
        assertEquals(DODICI, p.getOrarioFine());
        assertEquals(1, archivio.salvataggi);
        assertEquals(1, notifiche.modifiche);
        assertEquals(Collections.singletonList(p), notifiche.ultimeNotificate);
    }

    @Test
    public void testModificaSingolaOccorrenza2() throws Exception {
        //la nuova fascia si sovrappone solo a quella vecchia della stessa prenotazione: nessun conflitto
        Prenotazione p = aggiungi("p1", a1, bianchi, LUNEDI, NOVE, UNDICI);
        service.modificaSingolaOccorrenza("p1", "A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                LUNEDI, DIECI, DODICI);
        assertEquals(DIECI, p.getOrarioInizio());
        assertEquals(DODICI, p.getOrarioFine());
    }

    @Test
    public void testModificaSingolaOccorrenza3() throws Exception {
        //in una serie viene modificata solo l'occorrenza indicata, che resta nella serie
        aggiungiSerie();
        service.modificaSingolaOccorrenza("o2", "B2", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                LUNEDI.plusWeeks(1), NOVE, UNDICI);
        assertSame(b2, cerca("o2").getAula());
        assertEquals("s1", cerca("o2").getIdSerie());
        assertSame(a1, cerca("o1").getAula());
        assertSame(a1, cerca("o3").getAula());
        assertSame(a1, cerca("o4").getAula());
    }

    @Test
    public void testModificaSingolaOccorrenza4() throws Exception {
        //una prenotazione già passata si può modificare se la data resta la stessa
        Prenotazione p = aggiungi("p1", a1, bianchi, IERI, NOVE, UNDICI);
        service.modificaSingolaOccorrenza("p1", "A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "Fisica",
                IERI, NOVE, UNDICI);
        assertEquals("Fisica", p.getDenominazione());
    }

    @Test
    public void testModificaSingolaOccorrenza5() throws Exception {
        //spostare una prenotazione su una data passata non è ammesso
        Prenotazione p = aggiungi("p1", a1, bianchi, LUNEDI, NOVE, UNDICI);
        try {
            service.modificaSingolaOccorrenza("p1", "A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                    IERI, NOVE, UNDICI);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("data", e.getCampo());
        }
        assertEquals(LUNEDI, p.getData());
    }

    @Test
    public void testModificaSingolaOccorrenza6() throws Exception {
        try {
            service.modificaSingolaOccorrenza("inesistente", "A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE,
                    "IS", LUNEDI, NOVE, UNDICI);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("prenotazione", e.getCampo());
        }
    }

    @Test
    public void testModificaSingolaOccorrenza7() throws Exception {
        //conflitto con un'altra prenotazione: la prenotazione resta com'era
        Prenotazione p = aggiungi("p1", a1, bianchi, LUNEDI, NOVE, UNDICI);
        Prenotazione altra = aggiungi("p2", b2, verdi, LUNEDI, DIECI, DODICI);
        try {
            service.modificaSingolaOccorrenza("p1", "B2", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                    LUNEDI, NOVE, UNDICI);
            fail();
        } catch (SovrapposizioneException e) {
            assertEquals(Collections.singletonList(altra), e.getConflitti());
        }
        assertSame(a1, p.getAula());
        assertEquals(0, archivio.salvataggi);
        assertEquals(0, notifiche.modifiche);
    }

    @Test
    public void testModificaSingolaOccorrenza8() throws Exception {
        //salvataggio non riuscito: la prenotazione riprende tutti i valori precedenti
        Prenotazione p = aggiungi("p1", a1, bianchi, LUNEDI, NOVE, UNDICI);
        archivio.salvataggioFallisce = true;
        try {
            service.modificaSingolaOccorrenza("p1", "B2", "marco.verdi@unisa.it", TipoAttivita.ESAME, "BD",
                    LUNEDI.plusDays(1), DIECI, DODICI);
            fail();
        } catch (ArchivioException e) {
            assertSame(a1, p.getAula());
            assertSame(bianchi, p.getDocente());
            assertEquals(TipoAttivita.LEZIONE, p.getTipologia());
            assertEquals("Ingegneria del Software", p.getDenominazione());
            assertEquals(LUNEDI, p.getData());
            assertEquals(NOVE, p.getOrarioInizio());
            assertEquals(UNDICI, p.getOrarioFine());
            assertEquals(0, notifiche.modifiche);
        }
    }

    // ---------------- modificaOccorrenzeFuture ----------------

    @Test
    public void testModificaOccorrenzeFuture1() throws Exception {
        //dalla seconda occorrenza in poi: la prima resta invariata, le altre mantengono la propria data
        aggiungiSerie();
        EsitoInvio esito = service.modificaOccorrenzeFuture("o2", "B2", "marco.verdi@unisa.it", TipoAttivita.ESAME,
                "Basi di Dati", DIECI, DODICI);
        assertEquals(EsitoInvio.INVIATO, esito);
        assertSame(a1, cerca("o1").getAula());
        assertEquals(NOVE, cerca("o1").getOrarioInizio());
        for (int i = 2; i <= 4; i++) {
            Prenotazione p = cerca("o" + i);
            assertSame(b2, p.getAula());
            assertSame(verdi, p.getDocente());
            assertEquals(TipoAttivita.ESAME, p.getTipologia());
            assertEquals("Basi di Dati", p.getDenominazione());
            assertEquals(LUNEDI.plusWeeks(i - 1), p.getData());
            assertEquals(DIECI, p.getOrarioInizio());
            assertEquals(DODICI, p.getOrarioFine());
            assertEquals("s1", p.getIdSerie());
        }
    }

    @Test
    public void testModificaOccorrenzeFuture2() throws Exception {
        //un solo salvataggio e una sola notifica riepilogativa con le occorrenze modificate
        aggiungiSerie();
        service.modificaOccorrenzeFuture("o3", "A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS", NOVE, DODICI);
        assertEquals(1, archivio.salvataggi);
        assertEquals(1, notifiche.modifiche);
        assertEquals(Arrays.asList(cerca("o3"), cerca("o4")), notifiche.ultimeNotificate);
    }

    @Test
    public void testModificaOccorrenzeFuture3() throws Exception {
        //le nuove fasce si sovrappongono solo a quelle vecchie della serie: nessun conflitto
        aggiungiSerie();
        service.modificaOccorrenzeFuture("o1", "A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS", DIECI, DODICI);
        for (int i = 1; i <= 4; i++) {
            assertEquals(DIECI, cerca("o" + i).getOrarioInizio());
        }
    }

    @Test
    public void testModificaOccorrenzeFuture4() throws Exception {
        //un conflitto su una sola occorrenza blocca la modifica di tutte
        aggiungiSerie();
        Prenotazione altra = aggiungi("p1", b2, verdi, LUNEDI.plusWeeks(3), NOVE, DIECI);
        try {
            service.modificaOccorrenzeFuture("o2", "B2", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                    NOVE, UNDICI);
            fail();
        } catch (SovrapposizioneException e) {
            assertEquals(Collections.singletonList(altra), e.getConflitti());
        }
        for (int i = 1; i <= 4; i++) {
            assertSame(a1, cerca("o" + i).getAula());
        }
        assertEquals(0, notifiche.modifiche);
    }

    @Test
    public void testModificaOccorrenzeFuture5() throws Exception {
        //una prenotazione singola si modifica con modificaSingolaOccorrenza
        Prenotazione p = aggiungi("p1", a1, bianchi, LUNEDI, NOVE, UNDICI);
        try {
            service.modificaOccorrenzeFuture("p1", "B2", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE, "IS",
                    NOVE, UNDICI);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("prenotazione", e.getCampo());
        }
        assertSame(a1, p.getAula());
    }

    @Test
    public void testModificaOccorrenzeFuture6() throws Exception {
        try {
            service.modificaOccorrenzeFuture("inesistente", "A1", "laura.bianchi@unisa.it", TipoAttivita.LEZIONE,
                    "IS", NOVE, UNDICI);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("prenotazione", e.getCampo());
        }
    }

    @Test
    public void testModificaOccorrenzeFuture7() throws Exception {
        //salvataggio non riuscito: tutte le occorrenze riprendono i valori precedenti
        aggiungiSerie();
        archivio.salvataggioFallisce = true;
        try {
            service.modificaOccorrenzeFuture("o2", "B2", "marco.verdi@unisa.it", TipoAttivita.ESAME, "BD",
                    DIECI, DODICI);
            fail();
        } catch (ArchivioException e) {
            for (int i = 1; i <= 4; i++) {
                Prenotazione p = cerca("o" + i);
                assertSame(a1, p.getAula());
                assertSame(bianchi, p.getDocente());
                assertEquals("Ingegneria del Software", p.getDenominazione());
                assertEquals(NOVE, p.getOrarioInizio());
                assertEquals(UNDICI, p.getOrarioFine());
            }
            assertEquals(0, notifiche.modifiche);
        }
    }

    // ---------------- cancellaSingolaOccorrenza ----------------

    @Test
    public void testCancellaSingolaOccorrenza1() throws Exception {
        Prenotazione p = aggiungi("p1", a1, bianchi, LUNEDI, NOVE, UNDICI);
        Prenotazione altra = aggiungi("p2", b2, verdi, LUNEDI, NOVE, UNDICI);
        EsitoInvio esito = service.cancellaSingolaOccorrenza("p1");
        assertEquals(EsitoInvio.INVIATO, esito);
        assertEquals(Collections.singletonList(altra), archivio.getPrenotazioni());
        assertEquals(1, archivio.salvataggi);
        assertEquals(1, notifiche.cancellazioni);
        assertEquals(Collections.singletonList(p), notifiche.ultimeNotificate);
    }

    @Test
    public void testCancellaSingolaOccorrenza2() throws Exception {
        //le altre occorrenze della serie restano intatte
        aggiungiSerie();
        service.cancellaSingolaOccorrenza("o2");
        assertNull(cerca("o2"));
        assertNotNull(cerca("o1"));
        assertNotNull(cerca("o3"));
        assertNotNull(cerca("o4"));
    }

    @Test
    public void testCancellaSingolaOccorrenza3() throws Exception {
        try {
            service.cancellaSingolaOccorrenza("inesistente");
            fail();
        } catch (ValidazioneException e) {
            assertEquals("prenotazione", e.getCampo());
        }
        assertEquals(0, notifiche.cancellazioni);
    }

    @Test
    public void testCancellaSingolaOccorrenza4() throws Exception {
        aggiungi("p1", a1, bianchi, LUNEDI, NOVE, UNDICI);
        archivio.salvataggioFallisce = true;
        try {
            service.cancellaSingolaOccorrenza("p1");
            fail();
        } catch (ArchivioException e) {
            assertNotNull(cerca("p1"));
            assertEquals(0, notifiche.cancellazioni);
        }
    }

    // ---------------- cancellaOccorrenzeFuture ----------------

    @Test
    public void testCancellaOccorrenzeFuture1() throws Exception {
        //dalla terza occorrenza in poi: le prime due restano
        aggiungiSerie();
        EsitoInvio esito = service.cancellaOccorrenzeFuture("o3");
        assertEquals(EsitoInvio.INVIATO, esito);
        assertNotNull(cerca("o1"));
        assertNotNull(cerca("o2"));
        assertNull(cerca("o3"));
        assertNull(cerca("o4"));
        assertEquals(1, archivio.salvataggi);
        assertEquals(1, notifiche.cancellazioni);
        assertEquals(2, notifiche.ultimeNotificate.size());
    }

    @Test
    public void testCancellaOccorrenzeFuture2() throws Exception {
        //una prenotazione singola si cancella con cancellaSingolaOccorrenza
        aggiungi("p1", a1, bianchi, LUNEDI, NOVE, UNDICI);
        try {
            service.cancellaOccorrenzeFuture("p1");
            fail();
        } catch (ValidazioneException e) {
            assertEquals("prenotazione", e.getCampo());
        }
        assertNotNull(cerca("p1"));
    }

    @Test
    public void testCancellaOccorrenzeFuture3() throws Exception {
        aggiungiSerie();
        archivio.salvataggioFallisce = true;
        try {
            service.cancellaOccorrenzeFuture("o2");
            fail();
        } catch (ArchivioException e) {
            assertEquals(4, archivio.getPrenotazioni().size());
            assertEquals(0, notifiche.cancellazioni);
        }
    }

    // ---------------- cancellaInteraSerie ----------------

    @Test
    public void testCancellaInteraSerie1() throws Exception {
        //vengono rimosse tutte le occorrenze della serie e solo quelle
        aggiungiSerie();
        Prenotazione singola = aggiungi("p1", b2, verdi, LUNEDI, NOVE, UNDICI);
        EsitoInvio esito = service.cancellaInteraSerie("s1");
        assertEquals(EsitoInvio.INVIATO, esito);
        assertEquals(Collections.singletonList(singola), archivio.getPrenotazioni());
        assertEquals(1, archivio.salvataggi);
        assertEquals(1, notifiche.cancellazioni);
        assertEquals(4, notifiche.ultimeNotificate.size());
    }

    @Test
    public void testCancellaInteraSerie2() throws Exception {
        try {
            service.cancellaInteraSerie("inesistente");
            fail();
        } catch (ValidazioneException e) {
            assertEquals("prenotazione", e.getCampo());
        }
    }

    @Test
    public void testCancellaInteraSerie3() throws Exception {
        aggiungiSerie();
        archivio.salvataggioFallisce = true;
        try {
            service.cancellaInteraSerie("s1");
            fail();
        } catch (ArchivioException e) {
            assertEquals(4, archivio.getPrenotazioni().size());
            assertEquals(0, notifiche.cancellazioni);
        }
    }

    // ---------------- reinviaNotifica ----------------

    @Test
    public void testReinviaNotifica1(){
        //il servizio delega a NotificaService e ne restituisce l'esito, senza toccare l'archivio
        notifiche.esito = EsitoInvio.FALLITO;
        assertEquals(EsitoInvio.FALLITO, service.reinviaNotifica());
        assertEquals(1, notifiche.reinvii);
        assertEquals(0, archivio.salvataggi);
    }

    // ---------------- Servizio di notifica di prova ----------------

    /**
     * Servizio di notifica che non invia nulla: conta le richieste, ricorda le ultime
     * prenotazioni notificate e restituisce l'esito impostato dal test.
     */
    private static class NotificaDiProva implements NotificaService {

        private EsitoInvio esito = EsitoInvio.INVIATO;
        private List<Prenotazione> ultimeNotificate;
        private int conferme;
        private int modifiche;
        private int cancellazioni;
        private int reinvii;

        @Override
        public EsitoInvio inviaConferma(List<Prenotazione> prenotazioni){
            conferme++;
            ultimeNotificate = new ArrayList<>(prenotazioni);
            return esito;
        }

        @Override
        public EsitoInvio inviaModifica(List<Prenotazione> prenotazioni){
            modifiche++;
            ultimeNotificate = new ArrayList<>(prenotazioni);
            return esito;
        }

        @Override
        public EsitoInvio inviaCancellazione(List<Prenotazione> prenotazioni){
            cancellazioni++;
            ultimeNotificate = new ArrayList<>(prenotazioni);
            return esito;
        }

        @Override
        public EsitoInvio reinviaNotifica(){
            reinvii++;
            return esito;
        }
    }
}
