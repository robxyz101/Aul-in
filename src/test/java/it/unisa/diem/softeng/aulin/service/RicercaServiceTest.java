/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package it.unisa.diem.softeng.aulin.service;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Docente;
import it.unisa.diem.softeng.aulin.model.Edificio;
import it.unisa.diem.softeng.aulin.model.Prenotazione;
import it.unisa.diem.softeng.aulin.model.TipoAttivita;
import it.unisa.diem.softeng.aulin.model.ValidazioneException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.*;
import org.junit.Before;
import org.junit.Test;

public class RicercaServiceTest {

    private ArchivioMemoria archivio;
    private RicercaService service;

    private Edificio edificioC;
    private Edificio edificioE2;

    private Aula aulaA1;
    private Aula aulaB2;
    private Aula aulaC3;

    private Docente docRossi;
    private Docente docBianchi;
    private Docente docVerdi;

    private Prenotazione p1;
    private Prenotazione p2;
    private Prenotazione p3;

    @Before
    public void setUp() {
        archivio = new ArchivioMemoria();
        service = new RicercaService(archivio);

        edificioC = new Edificio("Edificio C");
        edificioE2 = new Edificio("Edificio E2");
        archivio.setEdifici(Arrays.asList(edificioC, edificioE2));

        aulaA1 = new Aula("A1", "Aula Magna", edificioC, "0", 120);
        aulaB2 = new Aula("B2", "Aula Beta", edificioE2, "1", 60);
        aulaC3 = new Aula("C3", "Laboratorio Informatica", edificioE2, "2", 80);
        archivio.setAule(Arrays.asList(aulaC3, aulaA1, aulaB2));

        docRossi = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        docBianchi = new Docente("l.bianchi@unisa.it", "Laura", "Bianchi");
        docVerdi = new Docente("a.bianchi@unisa.it", "Alberto", "Bianchi");
        archivio.setDocenti(Arrays.asList(docRossi, docBianchi, docVerdi));

        p1 = new Prenotazione(aulaA1, docRossi, TipoAttivita.LEZIONE,
                "Ingegneria del Software", LocalDate.of(2026, 11, 18),
                LocalTime.of(9, 0), LocalTime.of(11, 0));
        p2 = new Prenotazione(aulaB2, docBianchi, TipoAttivita.SEMINARIO,
                "Cloud Computing", LocalDate.of(2026, 11, 18),
                LocalTime.of(14, 0), LocalTime.of(16, 0));
        p3 = new Prenotazione(aulaA1, docBianchi, TipoAttivita.ESAME,
                "Appello Ingegneria del Software", LocalDate.of(2026, 11, 25),
                LocalTime.of(10, 0), LocalTime.of(13, 0));
        archivio.setPrenotazioni(Arrays.asList(p3, p2, p1));
    }

    // --- Costruttore ---

    @Test(expected = AssertionError.class)
    public void testRicercaService1() {
        // le asserzioni sono attive nei test eseguiti con Maven
        new RicercaService(null);
    }

    // --- cercaDocenti ---

    @Test
    public void testCercaDocenti1() {
        List<Docente> risultato = service.cercaDocenti(null);

        assertEquals(3, risultato.size());
        assertEquals(docVerdi, risultato.get(0));
        assertEquals(docBianchi, risultato.get(1));
        assertEquals(docRossi, risultato.get(2));
    }

    @Test
    public void testCercaDocenti2() {
        List<Docente> risultato = service.cercaDocenti("   ");
        assertEquals(3, risultato.size());
    }

    @Test
    public void testCercaDocenti3() {
        List<Docente> risultato = service.cercaDocenti("  BIANC ");

        assertEquals(2, risultato.size());
        assertEquals(docVerdi, risultato.get(0));
        assertEquals(docBianchi, risultato.get(1));
    }

    @Test
    public void testCercaDocenti4() {
        List<Docente> risultato = service.cercaDocenti("M.ROSSI@UNISA.IT");

        assertEquals(1, risultato.size());
        assertEquals(docRossi, risultato.get(0));
    }

    @Test
    public void testCercaDocenti5() {
        List<Docente> risultato = service.cercaDocenti("inesistente");
        assertTrue(risultato.isEmpty());
    }

    // --- cercaAule ---

    @Test
    public void testCercaAule1() {
        List<Aula> risultato = service.cercaAule(null, null);

        assertEquals(3, risultato.size());
        assertEquals(aulaA1, risultato.get(0));
        assertEquals(aulaB2, risultato.get(1));
        assertEquals(aulaC3, risultato.get(2));
    }

    @Test
    public void testCercaAule2() {
        List<Aula> risultato = service.cercaAule("  magna ", null);

        assertEquals(1, risultato.size());
        assertEquals(aulaA1, risultato.get(0));
    }

    @Test
    public void testCercaAule3() {
        List<Aula> risultato = service.cercaAule("c3", 70);

        assertEquals(1, risultato.size());
        assertEquals(aulaC3, risultato.get(0));
    }

    @Test
    public void testCercaAule4() {
        List<Aula> risultato = service.cercaAule("   ", 80);

        assertEquals(2, risultato.size());
        assertEquals(aulaA1, risultato.get(0));
        assertEquals(aulaC3, risultato.get(1));
    }

    @Test
    public void testCercaAule5() {
        List<Aula> risultato = service.cercaAule("Aula", 200);
        assertTrue(risultato.isEmpty());
    }

    // --- trovaAuleDisponibili ---

    @Test
    public void testTrovaAuleDisponibili1() {
        // p1 occupa aulaA1 dalle 9:00 alle 11:00 del 18/11/2026
        List<Aula> risultato = service.trovaAuleDisponibili(
                LocalDate.of(2026, 11, 18), LocalTime.of(10, 0), LocalTime.of(12, 0), null, null);

        assertEquals(2, risultato.size());
        assertEquals(aulaB2, risultato.get(0));
        assertEquals(aulaC3, risultato.get(1));
    }

    @Test
    public void testTrovaAuleDisponibili2() {
        // Fascia adiacente [11:00, 13:00): aulaA1 e' libera
        List<Aula> risultato = service.trovaAuleDisponibili(
                LocalDate.of(2026, 11, 18), LocalTime.of(11, 0), LocalTime.of(13, 0), 70, "edificio e2");

        assertEquals(1, risultato.size());
        assertEquals(aulaC3, risultato.get(0));
    }

    @Test(expected = ValidazioneException.class)
    public void testTrovaAuleDisponibili3() {
        service.trovaAuleDisponibili(null, LocalTime.of(9, 0), LocalTime.of(11, 0), null, null);
    }

    @Test(expected = ValidazioneException.class)
    public void testTrovaAuleDisponibili4() {
        service.trovaAuleDisponibili(LocalDate.of(2026, 11, 18), null, LocalTime.of(11, 0), null, null);
    }

    @Test(expected = ValidazioneException.class)
    public void testTrovaAuleDisponibili5() {
        service.trovaAuleDisponibili(LocalDate.of(2026, 11, 18), LocalTime.of(9, 0), null, null, null);
    }

    @Test(expected = ValidazioneException.class)
    public void testTrovaAuleDisponibili6() {
        service.trovaAuleDisponibili(
                LocalDate.of(2026, 11, 18), LocalTime.of(11, 0), LocalTime.of(9, 0), null, null);
    }

    @Test(expected = ValidazioneException.class)
    public void testTrovaAuleDisponibili7() {
        service.trovaAuleDisponibili(
                LocalDate.of(2026, 11, 18), LocalTime.of(10, 0), LocalTime.of(10, 0), null, null);
    }

    // --- proponiAulaOttimale ---

    @Test
    public void testProponiAulaOttimale1() {
        // Tutte libere: capienze 60 (B2), 80 (C3), 120 (A1). Per 65 posti la piu' adatta e' C3 (80)
        Optional<Aula> ottimale = service.proponiAulaOttimale(
                LocalDate.of(2026, 11, 20), LocalTime.of(9, 0), LocalTime.of(11, 0), 65, null);

        assertTrue(ottimale.isPresent());
        assertEquals(aulaC3, ottimale.get());
    }

    @Test
    public void testProponiAulaOttimale2() {
        // A parita' di capienza sceglie quella con codice minore alfabeticamente
        Aula aulaA0 = new Aula("A0", "Aula Zero", edificioC, "0", 80);
        archivio.setAule(Arrays.asList(aulaC3, aulaA0, aulaA1));

        Optional<Aula> ottimale = service.proponiAulaOttimale(
                LocalDate.of(2026, 11, 20), LocalTime.of(9, 0), LocalTime.of(11, 0), 70, null);

        assertTrue(ottimale.isPresent());
        assertEquals(aulaA0, ottimale.get());
    }

    @Test
    public void testProponiAulaOttimale3() {
        // aulaA1 (120 posti) e' occupata dalle 9:00 alle 11:00; nessuna altra aula ha >= 100 posti
        Optional<Aula> ottimale = service.proponiAulaOttimale(
                LocalDate.of(2026, 11, 18), LocalTime.of(9, 30), LocalTime.of(10, 30), 100, null);

        assertFalse(ottimale.isPresent());
    }

    // --- trovaOccupazioniAula ---

    @Test
    public void testTrovaOccupazioniAula1() {
        List<Prenotazione> occupazioni = service.trovaOccupazioniAula(
                " a1 ", LocalDate.of(2026, 11, 18), LocalTime.of(10, 0), LocalTime.of(12, 0));

        assertEquals(1, occupazioni.size());
        assertEquals(p1, occupazioni.get(0));
    }

    @Test
    public void testTrovaOccupazioniAula2() {
        // Fascia adiacente: nessuna sovrapposizione
        List<Prenotazione> occupazioni = service.trovaOccupazioniAula(
                "A1", LocalDate.of(2026, 11, 18), LocalTime.of(11, 0), LocalTime.of(13, 0));

        assertTrue(occupazioni.isEmpty());
    }

    @Test(expected = ValidazioneException.class)
    public void testTrovaOccupazioniAula3() {
        service.trovaOccupazioniAula(
                "A1", LocalDate.of(2026, 11, 18), LocalTime.of(12, 0), LocalTime.of(10, 0));
    }

    // --- filtraPrenotazioni ---

    @Test
    public void testFiltraPrenotazioni1() {
        // Senza filtri restituisce tutto ordinato per data e ora
        List<Prenotazione> risultato = service.filtraPrenotazioni(null, null, null, null);

        assertEquals(3, risultato.size());
        assertEquals(p1, risultato.get(0));
        assertEquals(p2, risultato.get(1));
        assertEquals(p3, risultato.get(2));
    }

    @Test
    public void testFiltraPrenotazioni2() {
        List<Prenotazione> risultato = service.filtraPrenotazioni(" a1 ", "L.BIANCHI@UNISA.IT", null, null);

        assertEquals(1, risultato.size());
        assertEquals(p3, risultato.get(0));
    }

    @Test
    public void testFiltraPrenotazioni3() {
        List<Prenotazione> risultato = service.filtraPrenotazioni(
                null, null, LocalDate.of(2026, 11, 18), LocalDate.of(2026, 11, 18));

        assertEquals(2, risultato.size());
        assertEquals(p1, risultato.get(0));
        assertEquals(p2, risultato.get(1));
    }

    @Test
    public void testFiltraPrenotazioni4() {
        List<Prenotazione> risultato = service.filtraPrenotazioni(
                null, null, LocalDate.of(2026, 11, 20), null);

        assertEquals(1, risultato.size());
        assertEquals(p3, risultato.get(0));
    }

    @Test(expected = ValidazioneException.class)
    public void testFiltraPrenotazioni5() {
        service.filtraPrenotazioni(
                null, null, LocalDate.of(2026, 11, 25), LocalDate.of(2026, 11, 18));
    }

    // --- getPrenotazioniPerPeriodo ---

    @Test
    public void testGetPrenotazioniPerPeriodo1() {
        List<Prenotazione> risultato = service.getPrenotazioniPerPeriodo(
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), null, null);

        assertEquals(3, risultato.size());
        assertEquals(p1, risultato.get(0));
        assertEquals(p2, risultato.get(1));
        assertEquals(p3, risultato.get(2));
    }

    @Test
    public void testGetPrenotazioniPerPeriodo2() {
        List<Prenotazione> risultato = service.getPrenotazioniPerPeriodo(
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), null, "edificio e2");

        assertEquals(1, risultato.size());
        assertEquals(p2, risultato.get(0));
    }

    @Test
    public void testGetPrenotazioniPerPeriodo3() {
        List<Prenotazione> risultato = service.getPrenotazioniPerPeriodo(
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), " a1 ", "Edificio C");

        assertEquals(2, risultato.size());
        assertEquals(p1, risultato.get(0));
        assertEquals(p3, risultato.get(1));
    }
}