package com.example.stationski.skier.controllers;

import com.example.stationski.skier.dto.Requests;
import com.example.stationski.skier.entities.Color;
import com.example.stationski.skier.entities.Piste;
import com.example.stationski.skier.entities.Skier;
import com.example.stationski.skier.services.IPisteServices;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Pistes")
@RestController
@RequestMapping("/piste")
@RequiredArgsConstructor
public class PisteRestController {

    private final IPisteServices pisteServices;

    @PutMapping("/update")
    public Piste update(@RequestBody Requests.PisteInput piste) {
        return pisteServices.updatePiste(piste.toEntity());
    }

    @GetMapping("/search")
    public List<Piste> search(@RequestParam(required = false) Color color) {
        return pisteServices.search(color);
    }

    @GetMapping("/{id}/skiers")
    public Set<Skier> skiers(@PathVariable Long id) {
        return pisteServices.skiers(id);
    }

    @Operation(description = "Add Piste")
    @PostMapping("/add")
    public Piste addPiste(@RequestBody Requests.PisteInput piste) {
        return pisteServices.addPiste(piste.toEntity());
    }

    @Operation(description = "Retrieve all Pistes")
    @GetMapping("/all")
    public List<Piste> getAllPistes() {
        return pisteServices.retrieveAllPistes();
    }

    @Operation(description = "Retrieve Piste by Id")
    @GetMapping("/get/{id-piste}")
    public Piste getById(@PathVariable("id-piste") Long numPiste) {
        return pisteServices.retrievePiste(numPiste);
    }

    @Operation(description = "Delete Piste by Id")
    @DeleteMapping("/delete/{id-piste}")
    public void deleteById(@PathVariable("id-piste") Long numPiste) {
        pisteServices.removePiste(numPiste);
    }
}
