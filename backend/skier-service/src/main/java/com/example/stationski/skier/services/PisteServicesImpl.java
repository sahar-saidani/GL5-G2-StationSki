package com.example.stationski.skier.services;

import com.example.stationski.common.BusinessException;
import com.example.stationski.common.Checks;
import com.example.stationski.skier.entities.Color;
import com.example.stationski.skier.entities.Piste;
import com.example.stationski.skier.entities.Skier;
import com.example.stationski.skier.repositories.IPisteRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
@Transactional
public class PisteServicesImpl implements IPisteServices {

    private final IPisteRepository pisteRepository;

    @Override
    @Transactional(readOnly = true)
    public List<Piste> retrieveAllPistes() {
        return pisteRepository.findAll();
    }

    @Override
    public Piste addPiste(Piste piste) {
        Checks.require(piste.getNumPiste() == null, "Identifiant généré à la création");
        validate(piste);
        piste.setSkiers(new HashSet<>());
        return pisteRepository.save(piste);
    }

    @Override
    public void removePiste(Long numPiste) {
        Piste piste = findPiste(numPiste);
        if (!piste.getSkiers().isEmpty()) {
            throw BusinessException.conflict("Piste affectée à des skieurs : suppression refusée");
        }
        pisteRepository.delete(piste);
    }

    @Override
    @Transactional(readOnly = true)
    public Piste retrievePiste(Long numPiste) {
        return findPiste(numPiste);
    }

    private Piste findPiste(Long numPiste) {
        Checks.id(numPiste);
        return pisteRepository.findById(numPiste).orElseThrow(() -> BusinessException.missing("Piste"));
    }

    private void validate(Piste piste) {
        Checks.text(piste.getNamePiste(), "Nom de piste");
        Checks.require(piste.getColor() != null && piste.getLength() > 0 && piste.getSlope() >= 0 && piste.getSlope() <= 90,
                "Couleur, longueur positive et pente entre 0 et 90 degrés requises");
    }

    @Override
    public Piste updatePiste(Piste input) {
        validate(input);
        Piste current = findPiste(input.getNumPiste());
        current.setNamePiste(input.getNamePiste());
        current.setColor(input.getColor());
        current.setLength(input.getLength());
        current.setSlope(input.getSlope());
        return pisteRepository.save(current);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Piste> search(Color color) {
        return pisteRepository.findAll().stream()
                .filter(p -> color == null || p.getColor() == color)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Skier> skiers(Long id) {
        return findPiste(id).getSkiers();
    }
}
