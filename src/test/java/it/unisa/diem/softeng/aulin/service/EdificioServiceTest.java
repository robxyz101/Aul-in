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

public class EdificioServiceTest {

    private ArchivioMemoria archivio;
    private EdificioService service;

    @Before
    public void setUp() {
        archivio = new ArchivioMemoria();
        service = new EdificioService(archivio);
    }

    // --- Costruttore ---

    @Test(expected = AssertionError.class)
    public void testEdificioService1() {
        // le asserzioni sono attive nei test eseguiti con Maven
        new EdificioService(null);
    }

    // --- aggiungiEdificio ---

    @Test
    public void testAggiungiEdificio1() throws ArchivioException {
        Edificio creato = service.aggiungiEdificio("Edificio F4");

        assertEquals("Edificio F4", creato.getNome());
        assertEquals(1, archivio.getEdifici().size());
        assertTrue(archivio.getEdifici().contains(creato));
        assertEquals(1, archivio.salvataggi);
    }

    @Test
    public void testAggiungiEdificio2() throws ArchivioException {
        Edificio creato = service.aggiungiEdificio("  Edificio E2  ");

        assertEquals("Edificio E2", creato.getNome());
        assertEquals(1, archivio.getEdifici().size());
        assertEquals(1, archivio.salvataggi);
    }

    @Test(expected = ValidazioneException.class)
    public void testAggiungiEdificio3() throws ArchivioException {
        service.aggiungiEdificio("   ");
    }

    @Test(expected = ValidazioneException.class)
    public void testAggiungiEdificio4() throws ArchivioException {
        service.aggiungiEdificio(null);
    }

    @Test(expected = ValidazioneException.class)
    public void testAggiungiEdificio5() throws ArchivioException {
        service.aggiungiEdificio("Edificio F4");
        service.aggiungiEdificio("edificio f4");
    }

    @Test
    public void testAggiungiEdificio6() {
        archivio.salvataggioFallisce = true;

        try {
            service.aggiungiEdificio("Edificio D");
            fail("Attesa ArchivioException");
        } catch (ArchivioException ex) {
            assertTrue(archivio.getEdifici().isEmpty());
            assertEquals(0, archivio.salvataggi);
        }
    }

    // --- modificaEdificio ---

    @Test
    public void testModificaEdificio1() throws ArchivioException {
        Edificio f4 = service.aggiungiEdificio("Edificio F4");
        Aula aula = new Aula("PTE014", "Aula F4", f4, "0", 150);
        archivio.setAule(Collections.singletonList(aula));

        service.modificaEdificio("edificio f4", "Edificio F2");

        assertEquals("Edificio F2", f4.getNome());
        assertEquals("Edificio F2", aula.getEdificio().getNome());
        assertEquals(1, archivio.getEdifici().size());
        assertEquals(2, archivio.salvataggi);
    }

    @Test
    public void testModificaEdificio2() throws ArchivioException {
        Edificio f4 = service.aggiungiEdificio("edificio f4");

        service.modificaEdificio("edificio f4", "  Edificio F4  ");

        assertEquals("Edificio F4", f4.getNome());
        assertEquals(1, archivio.getEdifici().size());
        assertEquals(2, archivio.salvataggi);
    }

    @Test(expected = ValidazioneException.class)
    public void testModificaEdificio3() throws ArchivioException {
        service.aggiungiEdificio("Edificio F4");
        service.modificaEdificio("Edificio Inesistente", "Edificio C");
    }

    @Test(expected = ValidazioneException.class)
    public void testModificaEdificio4() throws ArchivioException {
        service.aggiungiEdificio("Edificio F4");
        service.modificaEdificio("Edificio F4", "   ");
    }

    @Test(expected = ValidazioneException.class)
    public void testModificaEdificio5() throws ArchivioException {
        service.aggiungiEdificio("Edificio F4");
        service.aggiungiEdificio("Edificio E2");

        service.modificaEdificio("Edificio F4", "edificio e2");
    }

    @Test
    public void testModificaEdificio6() throws ArchivioException {
        Edificio E2 = service.aggiungiEdificio("Edificio E2");
        Aula aula = new Aula("B056", "Aula B", E2, "0", 120);
        archivio.setAule(Collections.singletonList(aula));

        archivio.salvataggioFallisce = true;
        try {
            service.modificaEdificio("Edificio E2", "Edificio F4");
            fail("Attesa ArchivioException");
        } catch (ArchivioException ex) {
            assertEquals("Edificio E2", E2.getNome());
            assertEquals("Edificio E2", aula.getEdificio().getNome());
            assertEquals(1, archivio.salvataggi);
        }
    }

    // --- eliminaEdificio ---

    @Test
    public void testEliminaEdificio1() throws Exception {
        service.aggiungiEdificio("Edificio E2");

        service.eliminaEdificio("edificio e2");

        assertTrue(archivio.getEdifici().isEmpty());
        assertEquals(2, archivio.salvataggi);
    }

    @Test
    public void testEliminaEdificio2() throws Exception {
        Edificio C = service.aggiungiEdificio("Edificio C");
        Edificio e2 = service.aggiungiEdificio("Edificio E2");

        Aula a1 = new Aula("FSTEC-03PTE015", "Aula 1", C, "0", 140);
        Aula a2 = new Aula("FSTEC-03PTE034", "Aula 7", C, "0", 63);
        Aula a3 = new Aula("FINV-07EP01014", "Aula I", e2, "1", 200);
        archivio.setAule(Arrays.asList(a1, a2, a3));

        service.eliminaEdificio("Edificio C");

        assertEquals(1, archivio.getEdifici().size());
        assertEquals(e2, archivio.getEdifici().get(0));
        assertEquals(1, archivio.getAule().size());
        assertEquals(a3, archivio.getAule().get(0));
        assertEquals(3, archivio.salvataggi);
    }

    @Test(expected = ValidazioneException.class)
    public void testEliminaEdificio3() throws Exception {
        service.eliminaEdificio("Edificio Inesistente");
    }

    @Test
    public void testEliminaEdificio4() throws Exception {
        Edificio E2 = service.aggiungiEdificio("Edificio E2");
        Aula aulaOccupata = new Aula("A1", "Aula A", E2, "1", 100);
        Aula aulaLibera = new Aula("A2", "Aula B", E2, "2", 60);
        archivio.setAule(Arrays.asList(aulaOccupata, aulaLibera));

        Docente docente = new Docente("pritrova@unisa.it", "Pierluigi", "Ritrovato");
        Prenotazione p1 = new Prenotazione(aulaOccupata, docente, TipoAttivita.LEZIONE,
                "Ingegneria del Software", LocalDate.of(2026, 12, 9),
                LocalTime.of(9, 0), LocalTime.of(11, 0));
        Prenotazione p2 = new Prenotazione(aulaOccupata, docente, TipoAttivita.ESAME,
                "Appello IDS", LocalDate.of(2026, 12, 16),
                LocalTime.of(9, 0), LocalTime.of(12, 0));
        archivio.setPrenotazioni(Arrays.asList(p1, p2));

        try {
            service.eliminaEdificio("Edificio E2");
            fail("Attesa RiferimentoPendenteException");
        } catch (RiferimentoPendenteException ex) {
            assertEquals(1, ex.getAuleCollegate().size());
            assertEquals(aulaOccupata, ex.getAuleCollegate().get(0));
            assertEquals(2, ex.getPrenotazioniCollegate().size());
            assertEquals(1, archivio.getEdifici().size());
            assertEquals(2, archivio.getAule().size());
            assertEquals(1, archivio.salvataggi);
        }
    }

    @Test
    public void testEliminaEdificio5() throws Exception {
        Edificio f4 = service.aggiungiEdificio("Edificio F4");
        Aula a1 = new Aula("A1", "Aula 1", f4, "1", 100);
        archivio.setAule(Collections.singletonList(a1));

        archivio.salvataggioFallisce = true;
        try {
            service.eliminaEdificio("Edificio F4");
            fail("Attesa ArchivioException");
        } catch (ArchivioException ex) {
            assertEquals(1, archivio.getEdifici().size());
            assertEquals(1, archivio.getAule().size());
            assertEquals(1, archivio.salvataggi);
        }
    }

    // --- getTuttiEdifici ---

    @Test
    public void testGetTuttiEdifici1() {
        List<Edificio> risultato = service.getTuttiEdifici();
        assertTrue(risultato.isEmpty());
    }

    @Test
    public void testGetTuttiEdifici2() throws ArchivioException {
        service.aggiungiEdificio("Edificio F");
        service.aggiungiEdificio("edificio d");
        service.aggiungiEdificio("Edificio E2");

        List<Edificio> risultato = service.getTuttiEdifici();

        assertEquals(3, risultato.size());
        assertEquals("edificio d", risultato.get(0).getNome());
        assertEquals("Edificio E2", risultato.get(1).getNome());
        assertEquals("Edificio F", risultato.get(2).getNome());
    }
}