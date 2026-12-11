package com.example.stationski.skier.services;

import com.example.stationski.skier.entities.Skier;
import com.example.stationski.skier.entities.TypeSubscription;
import java.util.List;
import org.springframework.data.domain.Page;

public interface ISkierServices {
    Skier updateSkier(Skier skier);

    Page<Skier> search(String name, String city, int page, int size);

    List<Skier> retrieveAllSkiers();

    Skier addSkier(Skier skier);

    Skier assignSkierToSubscription(Long numSkier, Long numSubscription);

    Skier addSkierAndAssignToCourse(Skier skier, Long numCourse);

    void removeSkier(Long numSkier);

    Skier retrieveSkier(Long numSkier);

    Skier assignSkierToPiste(Long numSkieur, Long numPiste);

    List<Skier> retrieveSkiersBySubscriptionType(TypeSubscription typeSubscription);
}
