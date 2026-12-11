package com.example.stationski.skier.repositories;

import com.example.stationski.skier.entities.Skier;
import com.example.stationski.skier.entities.Subscription;
import com.example.stationski.skier.entities.TypeSubscription;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ISkierRepository extends JpaRepository<Skier, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Skier s where s.numSkier = :id")
    Optional<Skier> lockById(@Param("id") Long id);

    Skier findBySubscription(Subscription subscription);

    List<Skier> findBySubscription_TypeSub(TypeSubscription typeSubscription);

    @Query("select s from Skier s where "
            + "(:name = '' or lower(concat(s.firstName, ' ', s.lastName)) like lower(concat('%', :name, '%'))) and "
            + "(:city = '' or lower(s.city) like lower(concat('%', :city, '%')))")
    Page<Skier> search(@Param("name") String name, @Param("city") String city, Pageable pageable);
}
