package com.example.stationski.skier.controllers;

import com.example.stationski.skier.dto.Requests;
import com.example.stationski.skier.entities.Skier;
import com.example.stationski.skier.entities.TypeSubscription;
import com.example.stationski.skier.services.ISkierServices;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Skieurs")
@RestController
@RequestMapping("/skier")
@RequiredArgsConstructor
public class SkierRestController {

    private final ISkierServices skierServices;

    @Operation(description = "Update Skier")
    @PutMapping("/update")
    public Skier update(@RequestBody Requests.SkierInput skier) {
        return skierServices.updateSkier(skier.toEntity());
    }

    @Operation(description = "Search skiers by name and city (paginated)")
    @GetMapping("/search")
    public Page<Skier> search(@RequestParam(defaultValue = "") String name,
                              @RequestParam(defaultValue = "") String city,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "20") int size) {
        return skierServices.search(name, city, page, size);
    }

    @Operation(description = "Add Skier")
    @PostMapping("/add")
    public Skier addSkier(@RequestBody Requests.SkierInput skier) {
        return skierServices.addSkier(skier.toEntity());
    }

    @Operation(description = "Add Skier And Assign To Course (appelle registration-service)")
    @PostMapping("/addAndAssign/{numCourse}")
    public Skier addSkierAndAssignToCourse(@RequestBody Requests.SkierInput skier,
                                           @PathVariable("numCourse") Long numCourse) {
        return skierServices.addSkierAndAssignToCourse(skier.toEntity(), numCourse);
    }

    @Operation(description = "Assign Skier To Subscription")
    @PutMapping("/assignToSub/{numSkier}/{numSub}")
    public Skier assignToSubscription(@PathVariable("numSkier") Long numSkier, @PathVariable("numSub") Long numSub) {
        return skierServices.assignSkierToSubscription(numSkier, numSub);
    }

    @Operation(description = "Assign Skier To Piste")
    @PutMapping("/assignToPiste/{numSkier}/{numPiste}")
    public Skier assignToPiste(@PathVariable("numSkier") Long numSkier, @PathVariable("numPiste") Long numPiste) {
        return skierServices.assignSkierToPiste(numSkier, numPiste);
    }

    @Operation(description = "Retrieve Skiers By Subscription Type")
    @GetMapping("/getSkiersBySubscription")
    public List<Skier> retrieveSkiersBySubscriptionType(@RequestParam TypeSubscription typeSubscription) {
        return skierServices.retrieveSkiersBySubscriptionType(typeSubscription);
    }

    @Operation(description = "Retrieve Skier by Id")
    @GetMapping("/get/{id-skier}")
    public Skier getById(@PathVariable("id-skier") Long numSkier) {
        return skierServices.retrieveSkier(numSkier);
    }

    @Operation(description = "Delete Skier by Id")
    @DeleteMapping("/delete/{id-skier}")
    public void deleteById(@PathVariable("id-skier") Long numSkier) {
        skierServices.removeSkier(numSkier);
    }

    @Operation(description = "Retrieve all Skiers")
    @GetMapping("/all")
    public List<Skier> getAllSkiers() {
        return skierServices.retrieveAllSkiers();
    }
}
