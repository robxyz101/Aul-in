package it.unisa.diem.softeng.aulin.model;

import static org.junit.Assert.*;

import org.junit.Before;
import org.junit.Test;

public class ImpostazioniTest {

    private Impostazioni impostazioni;

    @Before
    public void setUp(){
        impostazioni = new Impostazioni();
    }

    // ---------------- Costruttore ----------------

    @Test
    public void testImpostazioni1(){
        //valori predefiniti: notifiche attive e modalità normale
        assertTrue(impostazioni.isNotificheAttive());
        assertEquals(ModalitaVisualizzazione.NORMALE, impostazioni.getModalitaVisualizzazione());
    }

    @Test
    public void testImpostazioni2(){
        Impostazioni personalizzate = new Impostazioni(false, ModalitaVisualizzazione.HIGH_CONTRAST);
        assertFalse(personalizzate.isNotificheAttive());
        assertEquals(ModalitaVisualizzazione.HIGH_CONTRAST, personalizzate.getModalitaVisualizzazione());
    }

    @Test
    public void testImpostazioni3(){
        Impostazioni personalizzate = new Impostazioni(true, ModalitaVisualizzazione.EYE_REST);
        assertTrue(personalizzate.isNotificheAttive());
        assertEquals(ModalitaVisualizzazione.EYE_REST, personalizzate.getModalitaVisualizzazione());
    }

    @Test
    public void testImpostazioni4(){
        //il campo segnalato permette all'interfaccia di individuare il dato mancante
        try {
            new Impostazioni(true, null);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("modalitaVisualizzazione", e.getCampo());
        }
    }

    // ---------------- setNotificheAttive ----------------

    @Test
    public void testSetNotificheAttive1(){
        impostazioni.setNotificheAttive(false);
        assertFalse(impostazioni.isNotificheAttive());
        assertEquals(ModalitaVisualizzazione.NORMALE, impostazioni.getModalitaVisualizzazione());

        impostazioni.setNotificheAttive(true);
        assertTrue(impostazioni.isNotificheAttive());
    }

    // ---------------- setModalitaVisualizzazione ----------------

    @Test
    public void testSetModalitaVisualizzazione1(){
        impostazioni.setModalitaVisualizzazione(ModalitaVisualizzazione.HIGH_CONTRAST);
        assertEquals(ModalitaVisualizzazione.HIGH_CONTRAST, impostazioni.getModalitaVisualizzazione());
        assertTrue(impostazioni.isNotificheAttive());

        impostazioni.setModalitaVisualizzazione(ModalitaVisualizzazione.EYE_REST);
        assertEquals(ModalitaVisualizzazione.EYE_REST, impostazioni.getModalitaVisualizzazione());

        impostazioni.setModalitaVisualizzazione(ModalitaVisualizzazione.NORMALE);
        assertEquals(ModalitaVisualizzazione.NORMALE, impostazioni.getModalitaVisualizzazione());
    }

    @Test
    public void testSetModalitaVisualizzazione2(){
        //un valore nullo è rifiutato e la modalità precedente resta invariata
        impostazioni.setModalitaVisualizzazione(ModalitaVisualizzazione.HIGH_CONTRAST);
        try {
            impostazioni.setModalitaVisualizzazione(null);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("modalitaVisualizzazione", e.getCampo());
        }
        assertEquals(ModalitaVisualizzazione.HIGH_CONTRAST, impostazioni.getModalitaVisualizzazione());
    }
}