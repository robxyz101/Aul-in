package it.unisa.diem.softeng.aulin.model;

import static org.junit.Assert.*;
import org.junit.Test;

public class FormatiTest {

    @Test
    public void testIsCodiceAulaValido1() {
        assertTrue(Formati.isCodiceAulaValido("a-1"));
    }

    @Test
    public void testIsCodiceAulaValido2() {
        assertTrue(Formati.isCodiceAulaValido("PTE014"));
    }

    @Test
    public void testIsCodiceAulaValido3() {
        assertTrue(Formati.isCodiceAulaValido("A12345678901234"));
    }

    @Test
    public void testIsCodiceAulaValido4() {
        assertFalse(Formati.isCodiceAulaValido("A"));
    }

    @Test
    public void testIsCodiceAulaValido5() {
        assertFalse(Formati.isCodiceAulaValido("A123456789012345"));
    }

    @Test
    public void testIsCodiceAulaValido6() {
        assertFalse(Formati.isCodiceAulaValido("A1@"));
    }

    @Test
    public void testIsCodiceAulaValido7() {
        assertFalse(Formati.isCodiceAulaValido("A 1"));
    }

    @Test
    public void testIsCodiceAulaValido8() {
        assertFalse(Formati.isCodiceAulaValido(""));
    }

    @Test
    public void testIsCodiceAulaValido9() {
        assertFalse(Formati.isCodiceAulaValido("   "));
    }

    @Test(expected = ValidazioneException.class)
    public void testIsCodiceAulaValido10() {
        Formati.isCodiceAulaValido(null);
    }

    @Test
    public void testIsEmailValida1() {
        assertTrue(Formati.isEmailValida("pritrova@unisa.it"));
    }

    @Test
    public void testIsEmailValida2() {
        assertTrue(Formati.isEmailValida("nome_cognome+1%test-2@studenti.unisa.it"));
    }

    @Test
    public void testIsEmailValida3() {
        assertFalse(Formati.isEmailValida("lrundounisa.it"));
    }

    @Test
    public void testIsEmailValida4() {
        assertFalse(Formati.isEmailValida("@unisa.it"));
    }

    @Test
    public void testIsEmailValida5() {
        assertFalse(Formati.isEmailValida("l.greco@it"));
    }

    @Test
    public void testIsEmailValida6() {
        assertFalse(Formati.isEmailValida("n capuano@unisa.it"));
    }

    @Test
    public void testIsEmailValida7() {
        assertFalse(Formati.isEmailValida(""));
    }

    @Test(expected = ValidazioneException.class)
    public void testIsEmailValida8() {
        Formati.isEmailValida(null);
    }

    @Test
    public void testFormattaStringa1() {
        assertEquals("Edificio F4", Formati.formattaStringa("Edificio F4"));
    }

    @Test
    public void testFormattaStringa2() {
        assertEquals("Edificio E2", Formati.formattaStringa("  Edificio E2  "));
    }

    @Test
    public void testFormattaStringa3() {
        assertEquals("", Formati.formattaStringa("   "));
    }

    @Test
    public void testFormattaStringa4() {
        assertEquals("", Formati.formattaStringa(null));
    }
}