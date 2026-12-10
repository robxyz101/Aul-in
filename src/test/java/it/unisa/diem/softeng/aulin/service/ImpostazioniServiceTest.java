package it.unisa.diem.softeng.aulin.service;

import static org.junit.Assert.*;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Docente;
import it.unisa.diem.softeng.aulin.model.Edificio;
import it.unisa.diem.softeng.aulin.model.ModalitaVisualizzazione;
import it.unisa.diem.softeng.aulin.storage.ArchivioException;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Before;
import org.junit.Test;

public class ImpostazioniServiceTest {

    private ArchivioMemoria archivio;
    private ImpostazioniService service;

    private Edificio f4;
    private Aula a1;
    private Docente bianchi;

    @Before
    public void setUp(){
        f4 = new Edificio("Edificio F4");
        a1 = new Aula("A1", "Aula Alfa", f4, "1", 60);
        bianchi = new Docente("laura.bianchi@unisa.it", "Laura", "Bianchi");

        archivio = new ArchivioMemoria();
        service = new ImpostazioniService(archivio);
    }

    // ---------------- getImpostazioni ----------------

    @Test
    public void testGetImpostazioni1(){
        //valori predefiniti e stesso oggetto gestito dall'archivio
        assertSame(archivio.getImpostazioni(), service.getImpostazioni());
        assertTrue(service.getImpostazioni().isNotificheAttive());
        assertEquals(ModalitaVisualizzazione.NORMALE, service.getImpostazioni().getModalitaVisualizzazione());
    }

    // ---------------- isArchivioVuoto ----------------

    @Test
    public void testIsArchivioVuoto1(){
        assertTrue(service.isArchivioVuoto());
    }

    @Test
    public void testIsArchivioVuoto2(){
        //la presenza di almeno un edificio rende l'archivio non vuoto
        archivio.setEdifici(Collections.singletonList(f4));
        assertFalse(service.isArchivioVuoto());
    }

    @Test
    public void testIsArchivioVuoto3(){
        //anche la sola presenza di un docente rende l'archivio non vuoto
        archivio.setDocenti(Collections.singletonList(bianchi));
        assertFalse(service.isArchivioVuoto());
    }

    // ---------------- getAnagraficheMancanti ----------------

    @Test
    public void testGetAnagraficheMancanti1(){
        assertEquals(Arrays.asList("1 Edificio", "1 Aula", "1 Docente"), service.getAnagraficheMancanti());
    }

    @Test
    public void testGetAnagraficheMancanti2(){
        //inserito un edificio, restano mancanti aula e docente
        archivio.setEdifici(Collections.singletonList(f4));
        assertEquals(Arrays.asList("1 Aula", "1 Docente"), service.getAnagraficheMancanti());
    }

    @Test

    public void testGetAnagraficheMancanti3(){
        //con almeno un edificio, un'aula e un docente non manca alcuna anagrafica
        archivio.setEdifici(Collections.singletonList(f4));
        archivio.setAule(Collections.singletonList(a1));
        archivio.setDocenti(Collections.singletonList(bianchi));
        assertTrue(service.getAnagraficheMancanti().isEmpty());
    }

    // ---------------- isConfigurazioneMinimaCompleta ----------------

    @Test
    public void testIsConfigurazioneMinimaCompleta1(){
        //con archivio vuoto o solo parzialmente popolato la configurazione minima non è completa
        assertFalse(service.isConfigurazioneMinimaCompleta());
        archivio.setEdifici(Collections.singletonList(f4));
        assertFalse(service.isConfigurazioneMinimaCompleta());
    }

    @Test
    public void testIsConfigurazioneMinimaCompleta2(){
        archivio.setEdifici(Collections.singletonList(f4));
        archivio.setAule(Collections.singletonList(a1));
        archivio.setDocenti(Collections.singletonList(bianchi));
        assertTrue(service.isConfigurazioneMinimaCompleta());
    }

    // ---------------- aggiornaNotificheAttive ----------------

    @Test
    public void testAggiornaNotificheAttive1() throws Exception {
        //l'aggiornamento salva solo le impostazioni, senza riscrivere i dati dell'archivio
        service.aggiornaNotificheAttive(false);
        assertFalse(service.getImpostazioni().isNotificheAttive());
        assertEquals(1, archivio.salvataggiImpostazioni);

        service.aggiornaNotificheAttive(true);
        assertTrue(service.getImpostazioni().isNotificheAttive());
        assertEquals(2, archivio.salvataggiImpostazioni);
        assertEquals(0, archivio.salvataggi);
    }

    @Test
    public void testAggiornaNotificheAttive2() throws Exception {
        //salvataggio non riuscito: il nuovo stato resta comunque attivo in memoria
        archivio.salvataggioFallisce = true;
        try {
            service.aggiornaNotificheAttive(false);
            fail();
        } catch (ArchivioException e) {
            assertFalse(service.getImpostazioni().isNotificheAttive());
        }
    }

    // ---------------- aggiornaModalitaVisualizzazione ----------------

    @Test
    public void testAggiornaModalitaVisualizzazione1() throws Exception {
        //l'aggiornamento salva solo le impostazioni, senza riscrivere i dati dell'archivio
        service.aggiornaModalitaVisualizzazione(ModalitaVisualizzazione.HIGH_CONTRAST);
        assertEquals(ModalitaVisualizzazione.HIGH_CONTRAST,
                service.getImpostazioni().getModalitaVisualizzazione());
        assertEquals(1, archivio.salvataggiImpostazioni);
        assertEquals(0, archivio.salvataggi);
    }

    @Test
    public void testAggiornaModalitaVisualizzazione2() throws Exception {
        //salvataggio non riuscito: la modalità scelta resta comunque attiva in memoria
        archivio.salvataggioFallisce = true;
        try {
            service.aggiornaModalitaVisualizzazione(ModalitaVisualizzazione.EYE_REST);
            fail();
        } catch (ArchivioException e) {
            assertEquals(ModalitaVisualizzazione.EYE_REST,
                    service.getImpostazioni().getModalitaVisualizzazione());
        }
    }

    // ---------------- esportaBackup ----------------

    @Test
    public void testEsportaBackup1() throws Exception {
        //il servizio delega la creazione del backup all'archivio
        Path backup = Paths.get("backup.json");
        service.esportaBackup(backup);
        assertEquals(backup, archivio.ultimoBackup);
    }

    // ---------------- importaArchivio ----------------

    @Test
    public void testImportaArchivio1() throws Exception {
        //il servizio delega l'importazione all'archivio
        Path origine = Paths.get("origine.json");
        service.importaArchivio(origine);
        assertEquals(origine, archivio.ultimaImportazione);
    }
}