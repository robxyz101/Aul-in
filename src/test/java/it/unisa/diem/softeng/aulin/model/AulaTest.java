package it.unisa.diem.softeng.aulin.model;

import static org.junit.Assert.*;
import org.junit.Test;

public class AulaTest {

    @Test
    public void testAula1() {
        Edificio e = new Edificio("Edificio F4");
        Aula a = new Aula("A1", "Aula Magna", e, "0", 120);
        assertEquals("A1", a.getCodice());
        assertEquals("Aula Magna", a.getNome());
        assertSame(e, a.getEdificio());
        assertEquals("0", a.getPiano());
        assertEquals(120, a.getCapienza());
    }

    @Test
    public void testAula2() {
        Edificio e = new Edificio("Edificio E2");
        Aula a = new Aula(" pte-12 ", " Aula I ", e, " -1 ", 200);
        assertEquals("PTE-12", a.getCodice());
        assertEquals("Aula I", a.getNome());
        assertEquals("-1", a.getPiano());
        assertEquals(200, a.getCapienza());
    }

    @Test(expected = ValidazioneException.class)            // Formato codice non valido
    public void testAula3() {
        Edificio e = new Edificio("Edificio F4");
        new Aula("A", "Aula Piccola", e, "0", 30);
    }

    @Test(expected = ValidazioneException.class)            // Codice null
    public void testAula4() {
        Edificio e = new Edificio("Edificio F4");
        new Aula(null, "Aula Magna", e, "0", 120);
    }

    @Test(expected = ValidazioneException.class)            // Stringa nome vuota
    public void testAula5() {
        Edificio e = new Edificio("Edificio F4");
        new Aula("A1", "   ", e, "0", 120);
    }

    @Test(expected = ValidazioneException.class)            // Edificio null
    public void testAula6() {
        new Aula("A1", "Aula Magna", null, "0", 120);
    }

    @Test(expected = ValidazioneException.class)            // Stringa piano vuota
    public void testAula7() {
        Edificio e = new Edificio("Edificio F4");
        new Aula("A1", "Aula Magna", e, "  ", 120);
    }

    @Test(expected = ValidazioneException.class)            // Capienza nulla
    public void testAula8() {
        Edificio e = new Edificio("Edificio F4");
        new Aula("A1", "Aula Magna", e, "0", 0);
    }

    @Test(expected = ValidazioneException.class)            // Capienza negativa
    public void testAula9() {
        Edificio e = new Edificio("Edificio F4");
        new Aula("A1", "Aula Magna", e, "0", -10);
    }

    @Test
    public void testModifica1() {
        Edificio e1 = new Edificio("Edificio F4");
        Edificio e2 = new Edificio("Edificio E2");
        Aula a = new Aula("A1", "Aula A", e1, "0", 80);
        a.modifica(" c3 ", " Aula C ", e2, " 2 ", 100);
        assertEquals("C3", a.getCodice());
        assertEquals("Aula C", a.getNome());
        assertSame(e2, a.getEdificio());
        assertEquals("2", a.getPiano());
        assertEquals(100, a.getCapienza());
    }

    @Test(expected = ValidazioneException.class)            // Modifica con formato codice non valido
    public void testModifica2() {
        Edificio e = new Edificio("Edificio F4");
        Aula a = new Aula("A1", "Aula A", e, "0", 80);
        a.modifica("A1@", "Aula A", e, "0", 80);
    }

    @Test(expected = ValidazioneException.class)            // Modifica con stringa nome null
    public void testModifica3() {
        Edificio e = new Edificio("Edificio F4");
        Aula a = new Aula("A1", "Aula A", e, "0", 80);
        a.modifica("A1", null, e, "0", 80);
    }

    @Test(expected = ValidazioneException.class)            // Modifica con edificio null
    public void testModifica4() {
        Edificio e = new Edificio("Edificio F4");
        Aula a = new Aula("A1", "Aula A", e, "0", 80);
        a.modifica("A1", "Aula A", null, "0", 80);
    }

    @Test(expected = ValidazioneException.class)            // Modifica con stringa piano vuota
    public void testModifica5() {
        Edificio e = new Edificio("Edificio F4");
        Aula a = new Aula("A1", "Aula A", e, "0", 80);
        a.modifica("A1", "Aula A", e, "", 80);
    }

    @Test(expected = ValidazioneException.class)            // Modifica con capienza nulla
    public void testModifica6() {
        Edificio e = new Edificio("Edificio F4");
        Aula a = new Aula("A1", "Aula A", e, "0", 80);
        a.modifica("A1", "Aula A", e, "0", 0);
    }

    @Test
    public void testHaCapienzaSufficiente1() {
        Edificio e = new Edificio("Edificio F4");
        Aula a = new Aula("A1", "Aula A", e, "0", 50);
        assertTrue(a.haCapienzaSufficiente(30));
    }

    @Test
    public void testHaCapienzaSufficiente2() {
        Edificio e = new Edificio("Edificio F4");
        Aula a = new Aula("A1", "Aula A", e, "0", 50);
        assertTrue(a.haCapienzaSufficiente(50));
    }

    @Test
    public void testHaCapienzaSufficiente3() {
        Edificio e = new Edificio("Edificio F4");
        Aula a = new Aula("A1", "Aula A", e, "0", 50);
        assertFalse(a.haCapienzaSufficiente(60));
    }

    @Test
    public void testEquals1() {
        Edificio e = new Edificio("Edificio F4");
        Aula a1 = new Aula("B2", "Aula B", e, "1", 60);
        Aula a2 = new Aula("B2", "Aula M", e, "2", 90);
        assertTrue(a1.equals(a2));
    }

    @Test
    public void testEquals2() {
        Edificio e = new Edificio("Edificio F4");
        Aula a1 = new Aula("B2", "Aula B", e, "1", 60);
        Aula a2 = new Aula(" b2 ", "Aula B", e, "1", 60);
        assertTrue(a1.equals(a2));
    }

    @Test
    public void testEquals3() {
        Edificio e = new Edificio("Edificio F4");
        Aula a1 = new Aula("B2", "Aula B", e, "1", 60);
        Aula a2 = new Aula("C3", "Aula B", e, "1", 60);
        assertFalse(a1.equals(a2));
    }

    @Test
    public void testEquals4() {
        Edificio e = new Edificio("Edificio F4");
        Aula a1 = new Aula("B2", "Aula B", e, "1", 60);
        assertFalse(a1.equals(null));
    }

    @Test
    public void testHashCode1() {
        Edificio e = new Edificio("Edificio F4");
        Aula a1 = new Aula("B2", "Aula B", e, "1", 60);
        Aula a2 = new Aula("b2", "Aula C", e, "2", 80);
        assertEquals(a1.hashCode(), a2.hashCode());
    }

    @Test
    public void testToString1() {
        Edificio e = new Edificio("Edificio F4");
        Aula a = new Aula("B2", "Aula B", e, "1", 60);
        assertEquals("Aula B", a.toString());
    }

}