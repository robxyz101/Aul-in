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
import it.unisa.diem.softeng.aulin.storage.ArchivioException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;
import org.junit.Before;
import org.junit.Test;

public class DocenteServiceTest {

    private ArchivioMemoria archivio;
    private DocenteService service;

    @Before
    public void setUp() {
        archivio = new ArchivioMemoria();
        service = new DocenteService(archivio);
    }

    // --- Costruttore ---

    @Test(expected = AssertionError.class)
    public void testDocenteService1() {
        // le asserzioni sono attive nei test eseguiti con Maven
        new DocenteService(null);
    }

    // --- aggiungiDocente ---

    @Test
    public void testAggiungiDocente1() throws ArchivioException {
        Docente creato = service.aggiungiDocente("m.rossi@unisa.it", "Mario", "Rossi");

        assertEquals("m.rossi@unisa.it", creato.getMail());
        assertEquals("Mario", creato.getNome());
        assertEquals("Rossi", creato.getCognome());
        assertEquals(1, archivio.getDocenti().size());
        assertTrue(archivio.getDocenti().contains(creato));
        assertEquals(1, archivio.salvataggi);
    }

    @Test
    public void testAggiungiDocente2() throws ArchivioException {
        Docente creato = service.aggiungiDocente("  L.BIANCHI@UNISA.IT  ", "  Laura  ", "  Bianchi  ");

        assertEquals("l.bianchi@unisa.it", creato.getMail());
        assertEquals("Laura", creato.getNome());
        assertEquals("Bianchi", creato.getCognome());
        assertEquals(1, archivio.salvataggi);
    }

    @Test(expected = ValidazioneException.class)
    public void testAggiungiDocente3() throws ArchivioException {
        service.aggiungiDocente("mail_non_valida", "Mario", "Rossi");
    }

    @Test(expected = ValidazioneException.class)
    public void testAggiungiDocente4() throws ArchivioException {
        service.aggiungiDocente(null, "Mario", "Rossi");
    }

    @Test(expected = ValidazioneException.class)
    public void testAggiungiDocente5() throws ArchivioException {
        service.aggiungiDocente("m.rossi@unisa.it", "   ", "Rossi");
    }

    @Test(expected = ValidazioneException.class)
    public void testAggiungiDocente6() throws ArchivioException {
        service.aggiungiDocente("m.rossi@unisa.it", "Mario", "");
    }

    @Test(expected = ValidazioneException.class)
    public void testAggiungiDocente7() throws ArchivioException {
        service.aggiungiDocente("m.rossi@unisa.it", "Mario", "Rossi");
        service.aggiungiDocente("M.ROSSI@UNISA.IT", "Marco", "Rossi");
    }

    @Test
    public void testAggiungiDocente8() {
        archivio.salvataggioFallisce = true;

        try {
            service.aggiungiDocente("l.bianchi@unisa.it", "Laura", "Bianchi");
            fail("Attesa ArchivioException");
        } catch (ArchivioException ex) {
            assertTrue(archivio.getDocenti().isEmpty());
            assertEquals(0, archivio.salvataggi);
        }
    }

    // --- modificaDocente ---

    @Test
    public void testModificaDocente1() throws ArchivioException {
        Docente docente = service.aggiungiDocente("lrundo@unisa.it", "Leonardo", "Rundo");
        Aula aula = new Aula("FSTEC-03PTE034", "Aula 7", new Edificio("Edificio C"), "0", 63);
        Prenotazione p = new Prenotazione(aula, docente, TipoAttivita.LEZIONE,
                "Programmazione ad Oggetti", LocalDate.of(2026, 11, 18),
                LocalTime.of(8, 30), LocalTime.of(10, 30));
        archivio.setPrenotazioni(Collections.singletonList(p));

        service.modificaDocente("LRUNDO@UNISA.IT", "  leonardo.rundo@unisa.it ", " Leo ", " Rundo-Rossi ");

        assertEquals("leonardo.rundo@unisa.it", docente.getMail());
        assertEquals("Leo", docente.getNome());
        assertEquals("Rundo-Rossi", docente.getCognome());
        assertEquals("leonardo.rundo@unisa.it", p.getDocente().getMail());
        assertEquals(2, archivio.salvataggi);
    }

    @Test
    public void testModificaDocente2() throws ArchivioException {
        Docente docente = service.aggiungiDocente("m.rossi@unisa.it", "Mario", "Rossi");

        service.modificaDocente("M.ROSSI@UNISA.IT", "m.rossi@unisa.it", "Mariano", "Rossi");

        assertEquals("m.rossi@unisa.it", docente.getMail());
        assertEquals("Mariano", docente.getNome());
        assertEquals("Rossi", docente.getCognome());
        assertEquals(2, archivio.salvataggi);
    }

    @Test(expected = ValidazioneException.class)
    public void testModificaDocente3() throws ArchivioException {
        service.modificaDocente("inesistente@unisa.it", "nuova@unisa.it", "Mario", "Rossi");
    }

    @Test(expected = ValidazioneException.class)
    public void testModificaDocente4() throws ArchivioException {
        service.aggiungiDocente("m.rossi@unisa.it", "Mario", "Rossi");
        service.aggiungiDocente("l.bianchi@unisa.it", "Laura", "Bianchi");

        service.modificaDocente("m.rossi@unisa.it", "L.BIANCHI@UNISA.IT", "Mario", "Rossi");
    }

    @Test(expected = ValidazioneException.class)
    public void testModificaDocente5() throws ArchivioException {
        service.aggiungiDocente("m.rossi@unisa.it", "Mario", "Rossi");

        service.modificaDocente("m.rossi@unisa.it", "mail-sbagliata", "Mario", "Rossi");
    }

    @Test(expected = ValidazioneException.class)
    public void testModificaDocente6() throws ArchivioException {
        service.aggiungiDocente("m.rossi@unisa.it", "Mario", "Rossi");

        service.modificaDocente("m.rossi@unisa.it", "m.rossi@unisa.it", "   ", "Rossi");
    }

    @Test(expected = ValidazioneException.class)
    public void testModificaDocente7() throws ArchivioException {
        service.aggiungiDocente("m.rossi@unisa.it", "Mario", "Rossi");

        service.modificaDocente("m.rossi@unisa.it", "m.rossi@unisa.it", "Mario", null);
    }

    @Test
    public void testModificaDocente8() throws ArchivioException {
        Docente docente = service.aggiungiDocente("m.rossi@unisa.it", "Mario", "Rossi");

        archivio.salvataggioFallisce = true;
        try {
            service.modificaDocente("m.rossi@unisa.it", "nuova@unisa.it", "Marco", "Verdi");
            fail("Attesa ArchivioException");
        } catch (ArchivioException ex) {
            assertEquals("m.rossi@unisa.it", docente.getMail());
            assertEquals("Mario", docente.getNome());
            assertEquals("Rossi", docente.getCognome());
            assertEquals(1, archivio.salvataggi);
        }
    }

    // --- eliminaDocente ---

    @Test
    public void testEliminaDocente1() throws Exception {
        service.aggiungiDocente("m.rossi@unisa.it", "Mario", "Rossi");
        service.aggiungiDocente("l.bianchi@unisa.it", "Laura", "Bianchi");

        service.eliminaDocente("M.ROSSI@UNISA.IT");

        assertEquals(1, archivio.getDocenti().size());
        assertEquals("l.bianchi@unisa.it", archivio.getDocenti().get(0).getMail());
        assertEquals(3, archivio.salvataggi);
    }

    @Test(expected = ValidazioneException.class)
    public void testEliminaDocente2() throws Exception {
        service.eliminaDocente("inesistente@unisa.it");
    }

    @Test(expected = ValidazioneException.class)
    public void testEliminaDocente3() throws Exception {
        service.eliminaDocente("   ");
    }

    @Test
    public void testEliminaDocente4() throws Exception {
        Docente docente = service.aggiungiDocente("l.bianchi@unisa.it", "Laura", "Bianchi");
        Aula aula = new Aula("FINV-07EP01014", "Aula I", new Edificio("Edificio E2"), "1", 200);

        Prenotazione p1 = new Prenotazione(aula, docente, TipoAttivita.LEZIONE,
                "Programmazione Orientata agli Oggetti", LocalDate.of(2026, 12, 14),
                LocalTime.of(11, 0), LocalTime.of(13, 0));
        Prenotazione p2 = new Prenotazione(aula, docente, TipoAttivita.SEMINARIO,
                "Seminario Cloud", LocalDate.of(2026, 12, 21),
                LocalTime.of(15, 0), LocalTime.of(17, 0));
        archivio.setPrenotazioni(Arrays.asList(p1, p2));

        try {
            service.eliminaDocente("l.bianchi@unisa.it");
            fail("Attesa RiferimentoPendenteException");
        } catch (RiferimentoPendenteException ex) {
            assertEquals(2, ex.getPrenotazioniCollegate().size());
            assertTrue(ex.getAuleCollegate().isEmpty());
            assertEquals(1, archivio.getDocenti().size());
            assertEquals(1, archivio.salvataggi);
        }
    }

    @Test
    public void testEliminaDocente5() throws Exception {
        service.aggiungiDocente("l.bianchi@unisa.it", "Laura", "Bianchi");

        archivio.salvataggioFallisce = true;
        try {
            service.eliminaDocente("l.bianchi@unisa.it");
            fail("Attesa ArchivioException");
        } catch (ArchivioException ex) {
            assertEquals(1, archivio.getDocenti().size());
            assertEquals(1, archivio.salvataggi);
        }
    }

    // --- getTuttiDocentiOrdinati ---

    @Test
    public void testGetTuttiDocentiOrdinati1() {
        List<Docente> risultato = service.getTuttiDocentiOrdinati();
        assertTrue(risultato.isEmpty());
    }

    @Test
    public void testGetTuttiDocentiOrdinati2() throws ArchivioException {
        service.aggiungiDocente("m.verdi@unisa.it", "Marco", "Verdi");
        service.aggiungiDocente("g.bianchi@unisa.it", "giulia", "bianchi");
        service.aggiungiDocente("a.bianchi@unisa.it", "Alberto", "Bianchi");

        List<Docente> risultato = service.getTuttiDocentiOrdinati();

        assertEquals(3, risultato.size());
        assertEquals("a.bianchi@unisa.it", risultato.get(0).getMail());
        assertEquals("g.bianchi@unisa.it", risultato.get(1).getMail());
        assertEquals("m.verdi@unisa.it", risultato.get(2).getMail());
    }
}