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

public class AulaServiceTest {

    private ArchivioMemoria archivio;
    private AulaService service;
    private Edificio edificioC;
    private Edificio edificioE2;

    @Before
    public void setUp() {
        archivio = new ArchivioMemoria();
        service = new AulaService(archivio);

        edificioC = new Edificio("Edificio C");
        edificioE2 = new Edificio("Edificio E2");
        archivio.setEdifici(Arrays.asList(edificioC, edificioE2));
    }

    // --- Costruttore ---

    @Test(expected = AssertionError.class)
    public void testAulaService1() {
        // le asserzioni sono attive nei test eseguiti con Maven
        new AulaService(null);
    }

    // --- aggiungiAula ---

    @Test
    public void testAggiungiAula1() throws ArchivioException {
        Aula creata = service.aggiungiAula("FSTEC-03PTE015", "Aula 1", edificioC, "0", 140);

        assertEquals("FSTEC-03PTE015", creata.getCodice());
        assertEquals("Aula 1", creata.getNome());
        assertSame(edificioC, creata.getEdificio());
        assertEquals("0", creata.getPiano());
        assertEquals(140, creata.getCapienza());
        assertEquals(1, archivio.getAule().size());
        assertTrue(archivio.getAule().contains(creata));
        assertEquals(1, archivio.salvataggi);
    }

    @Test
    public void testAggiungiAula2() throws ArchivioException {
        Edificio copiaEdificio = new Edificio("edificio e2");
        Aula creata = service.aggiungiAula(" finv-07ep01014 ", " Aula I ", copiaEdificio, " 1 ", 200);

        assertEquals("FINV-07EP01014", creata.getCodice());
        assertEquals("Aula I", creata.getNome());
        assertSame(edificioE2, creata.getEdificio());
        assertEquals("1", creata.getPiano());
        assertEquals(1, archivio.salvataggi);
    }

    @Test(expected = ValidazioneException.class)
    public void testAggiungiAula3() throws ArchivioException {
        service.aggiungiAula("A", "Aula Piccola", edificioC, "0", 30);
    }

    @Test(expected = ValidazioneException.class)
    public void testAggiungiAula4() throws ArchivioException {
        service.aggiungiAula("A1", "   ", edificioC, "0", 50);
    }

    @Test(expected = ValidazioneException.class)
    public void testAggiungiAula5() throws ArchivioException {
        service.aggiungiAula("A1", "Aula Alfa", null, "0", 50);
    }

    @Test(expected = ValidazioneException.class)
    public void testAggiungiAula6() throws ArchivioException {
        Edificio nonRegistrato = new Edificio("Edificio F4");
        service.aggiungiAula("A1", "Aula Alfa", nonRegistrato, "0", 50);
    }

    @Test(expected = ValidazioneException.class)
    public void testAggiungiAula7() throws ArchivioException {
        service.aggiungiAula("A1", "Aula Alfa", edificioC, "0", 0);
    }

    @Test(expected = ValidazioneException.class)
    public void testAggiungiAula8() throws ArchivioException {
        service.aggiungiAula("FSTEC-03PTE015", "Aula 1", edificioC, "0", 140);
        service.aggiungiAula("fstec-03pte015", "Aula Duplicata", edificioE2, "1", 80);
    }

    @Test
    public void testAggiungiAula9() {
        archivio.salvataggioFallisce = true;

        try {
            service.aggiungiAula("B-12", "Aula B", edificioE2, "1", 60);
            fail("Attesa ArchivioException");
        } catch (ArchivioException ex) {
            assertTrue(archivio.getAule().isEmpty());
            assertEquals(0, archivio.salvataggi);
        }
    }

    // --- modificaAula ---

    @Test
    public void testModificaAula1() throws ArchivioException {
        Aula aula = service.aggiungiAula("FSTEC-03PTE034", "Aula 7", edificioC, "0", 63);
        Docente docente = new Docente("lrundo@unisa.it", "Leonardo", "Rundo");
        Prenotazione p = new Prenotazione(aula, docente, TipoAttivita.LEZIONE,
                "Programmazione ad Oggetti", LocalDate.of(2026, 11, 18),
                LocalTime.of(8, 30), LocalTime.of(10, 30));
        archivio.setPrenotazioni(Collections.singletonList(p));

        service.modificaAula("fstec-03pte034", "M1", "Aula M", new Edificio("Edificio E2"), "2", 90);

        assertEquals("M1", aula.getCodice());
        assertEquals("Aula M", aula.getNome());
        assertSame(edificioE2, aula.getEdificio());
        assertEquals("2", aula.getPiano());
        assertEquals(90, aula.getCapienza());
        assertEquals("M1", p.getAula().getCodice());
        assertEquals(2, archivio.salvataggi);
    }

    @Test
    public void testModificaAula2() throws ArchivioException {
        Aula aula = service.aggiungiAula("b-12", "Aula B", edificioE2, "0", 60);

        service.modificaAula("B-12", "B-12", "Aula B Rinnovata", edificioE2, "0", 175);

        assertEquals("B-12", aula.getCodice());
        assertEquals("Aula Beta Rinnovata", aula.getNome());
        assertEquals(175, aula.getCapienza());
        assertEquals(2, archivio.salvataggi);
    }

    @Test(expected = ValidazioneException.class)
    public void testModificaAula3() throws ArchivioException {
        service.modificaAula("INESISTENTE", "A1", "Aula 1", edificioC, "0", 100);
    }

    @Test(expected = ValidazioneException.class)
    public void testModificaAula4() throws ArchivioException {
        service.aggiungiAula("FSTEC-03PTE015", "Aula 1", edificioC, "0", 140);
        service.aggiungiAula("FINV-07EP01014", "Aula I", edificioE2, "1", 200);

        service.modificaAula("FSTEC-03PTE015", "finv-07ep01014", "Aula 1", edificioC, "0", 140);
    }

    @Test(expected = ValidazioneException.class)
    public void testModificaAula5() throws ArchivioException {
        service.aggiungiAula("A1", "Aula Alfa", edificioC, "0", 80);
        Edificio nonRegistrato = new Edificio("Edificio D");

        service.modificaAula("A1", "A1", "Aula Alfa", nonRegistrato, "0", 80);
    }

    @Test(expected = ValidazioneException.class)
    public void testModificaAula6() throws ArchivioException {
        service.aggiungiAula("A1", "Aula Alfa", edificioC, "0", 80);

        service.modificaAula("A1", "A1", "Aula Alfa", edificioC, "0", -5);
    }

    @Test
    public void testModificaAula7() throws ArchivioException {
        Aula aula = service.aggiungiAula("FSTEC-03PTE015", "Aula 1", edificioC, "0", 140);

        archivio.salvataggioFallisce = true;
        try {
            service.modificaAula("FSTEC-03PTE015", "C9", "Aula Modificata", edificioE2, "2", 95);
            fail("Attesa ArchivioException");
        } catch (ArchivioException ex) {
            assertEquals("FSTEC-03PTE015", aula.getCodice());
            assertEquals("Aula 1", aula.getNome());
            assertSame(edificioC, aula.getEdificio());
            assertEquals("0", aula.getPiano());
            assertEquals(140, aula.getCapienza());
            assertEquals(1, archivio.salvataggi);
        }
    }

    // --- eliminaAula ---

    @Test
    public void testEliminaAula1() throws Exception {
        service.aggiungiAula("FSTEC-03PTE015", "Aula 1", edificioC, "0", 140);
        service.aggiungiAula("FINV-07EP01014", "Aula I", edificioE2, "1", 200);

        service.eliminaAula("fstec-03pte015");

        assertEquals(1, archivio.getAule().size());
        assertEquals("FINV-07EP01014", archivio.getAule().get(0).getCodice());
        assertEquals(3, archivio.salvataggi);
    }

    @Test(expected = ValidazioneException.class)
    public void testEliminaAula2() throws Exception {
        service.eliminaAula("AULA-INESISTENTE");
    }

    @Test(expected = ValidazioneException.class)
    public void testEliminaAula3() throws Exception {
        service.eliminaAula("   ");
    }

    @Test
    public void testEliminaAula4() throws Exception {
        Aula aula = service.aggiungiAula("FINV-07EP01014", "Aula I", edificioE2, "1", 200);
        Docente docente = new Docente("l.bianchi@unisa.it", "Laura", "Bianchi");

        Prenotazione p1 = new Prenotazione(aula, docente, TipoAttivita.LEZIONE,
                "Programmazione Orientata agli Oggetti", LocalDate.of(2026, 12, 14),
                LocalTime.of(11, 0), LocalTime.of(13, 0));
        Prenotazione p2 = new Prenotazione(aula, docente, TipoAttivita.SEMINARIO,
                "Seminario Cloud", LocalDate.of(2026, 12, 21),
                LocalTime.of(15, 0), LocalTime.of(17, 0));
        archivio.setPrenotazioni(Arrays.asList(p1, p2));

        try {
            service.eliminaAula("FINV-07EP01014");
            fail("Attesa RiferimentoPendenteException");
        } catch (RiferimentoPendenteException ex) {
            assertEquals(2, ex.getPrenotazioniCollegate().size());
            assertTrue(ex.getAuleCollegate().isEmpty());
            assertEquals(1, archivio.getAule().size());
            assertEquals(1, archivio.salvataggi);
        }
    }

    @Test
    public void testEliminaAula5() throws Exception {
        service.aggiungiAula("B-12", "Aula Beta", edificioE2, "1", 60);

        archivio.salvataggioFallisce = true;
        try {
            service.eliminaAula("B-12");
            fail("Attesa ArchivioException");
        } catch (ArchivioException ex) {
            assertEquals(1, archivio.getAule().size());
            assertEquals(1, archivio.salvataggi);
        }
    }

    // --- getTutteAule ---

    @Test
    public void testGetTutteAule1() {
        List<Aula> risultato = service.getTutteAule();
        assertTrue(risultato.isEmpty());
    }

    @Test
    public void testGetTutteAule2() throws ArchivioException {
        service.aggiungiAula("FINV-07EP01014", "Aula I", edificioE2, "1", 200);
        service.aggiungiAula("A1", "aula alfa", edificioC, "0", 80);
        service.aggiungiAula("FSTEC-03PTE015", "Aula 1", edificioC, "0", 140);

        List<Aula> risultato = service.getTutteAule();

        assertEquals(3, risultato.size());
        assertEquals("Aula 1", risultato.get(0).getNome());
        assertEquals("aula alfa", risultato.get(1).getNome());
        assertEquals("Aula I", risultato.get(2).getNome());
    }
}