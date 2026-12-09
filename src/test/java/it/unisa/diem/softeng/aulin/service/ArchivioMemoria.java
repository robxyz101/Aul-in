package it.unisa.diem.softeng.aulin.service;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Docente;
import it.unisa.diem.softeng.aulin.model.Edificio;
import it.unisa.diem.softeng.aulin.model.Impostazioni;
import it.unisa.diem.softeng.aulin.model.Prenotazione;
import it.unisa.diem.softeng.aulin.storage.ArchivioDati;
import it.unisa.diem.softeng.aulin.storage.ArchivioException;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * @brief Astrazione dell'archivio in memoria usato nei test dei servizi al posto di ArchivioFile, con lo stesso contratto di ArchivioDati.
 * Non legge né scrive file: conta i salvataggi, ricorda i percorsi di backup e importazione
 * e può simulare un salvataggio non riuscito, per verificare il ripristino dello stato precedente.
 */
class ArchivioMemoria implements ArchivioDati {

    private List<Docente> docenti = new ArrayList<>();
    private List<Aula> aule = new ArrayList<>();
    private List<Edificio> edifici = new ArrayList<>();
    private List<Prenotazione> prenotazioni = new ArrayList<>();
    private Impostazioni impostazioni = new Impostazioni();

    /** Se true, salva() e salvaImpostazioni() lanciano ArchivioException. */
    boolean salvataggioFallisce;

    /** Numero di salvataggi riusciti dell'archivio. */
    int salvataggi;

    /** Numero di salvataggi riusciti delle impostazioni. */
    int salvataggiImpostazioni;

    /** Percorso dell'ultimo backup richiesto, oppure null. */
    Path ultimoBackup;

    /** Percorso dell'ultima importazione richiesta, oppure null. */
    Path ultimaImportazione;

    @Override
    public List<Docente> getDocenti(){
        return Collections.unmodifiableList(docenti);
    }

    @Override
    public void setDocenti(List<Docente> docenti){
        this.docenti = new ArrayList<>(docenti);
    }

    @Override
    public List<Aula> getAule(){
        return Collections.unmodifiableList(aule);
    }

    @Override
    public void setAule(List<Aula> aule){
        this.aule = new ArrayList<>(aule);
    }

    @Override
    public List<Edificio> getEdifici(){
        return Collections.unmodifiableList(edifici);
    }

    @Override
    public void setEdifici(List<Edificio> edifici){
        this.edifici = new ArrayList<>(edifici);
    }

    @Override
    public List<Prenotazione> getPrenotazioni(){
        return Collections.unmodifiableList(prenotazioni);
    }

    @Override
    public void setPrenotazioni(List<Prenotazione> prenotazioni){
        this.prenotazioni = new ArrayList<>(prenotazioni);
    }

    @Override
    public Optional<Prenotazione> getPrenotazionePerId(String id){
        for (Prenotazione p : prenotazioni) {
            if (p.getId().equals(id)) {
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Prenotazione> getPrenotazioniPerData(LocalDate data){
        List<Prenotazione> risultato = new ArrayList<>();
        for (Prenotazione p : prenotazioni) {
            if (p.getData().equals(data)) {
                risultato.add(p);
            }
        }
        return risultato;
    }

    @Override
    public List<Prenotazione> getPrenotazioniPerPeriodo(LocalDate da, LocalDate a){
        List<Prenotazione> risultato = new ArrayList<>();
        for (Prenotazione p : prenotazioni) {
            if (!p.getData().isBefore(da) && !p.getData().isAfter(a)) {
                risultato.add(p);
            }
        }
        return risultato;
    }

    @Override
    public List<Prenotazione> getPrenotazioniPerSerie(String idSerie){
        List<Prenotazione> risultato = new ArrayList<>();
        for (Prenotazione p : prenotazioni) {
            if (idSerie != null && idSerie.equals(p.getIdSerie())) {
                risultato.add(p);
            }
        }
        return risultato;
    }

    @Override
    public Impostazioni getImpostazioni(){
        return impostazioni;
    }

    @Override
    public void setImpostazioni(Impostazioni impostazioni){
        this.impostazioni = impostazioni;
    }

    @Override
    public void salva() throws ArchivioException {
        if (salvataggioFallisce) {
            throw new ArchivioException("Salvataggio simulato non riuscito.", new IOException("errore simulato"));
        }
        salvataggi++;
    }

    @Override
    public void salvaImpostazioni() throws ArchivioException {
        if (salvataggioFallisce) {
            throw new ArchivioException("Salvataggio simulato non riuscito.", new IOException("errore simulato"));
        }
        salvataggiImpostazioni++;
    }

    @Override
    public void carica(){
    }

    @Override
    public void creaBackup(Path percorso){
        ultimoBackup = percorso;
    }

    @Override
    public void importaDaFile(Path percorso){
        ultimaImportazione = percorso;
    }
}
