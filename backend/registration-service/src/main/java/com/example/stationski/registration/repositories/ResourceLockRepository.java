package com.example.stationski.registration.repositories;

import com.example.stationski.registration.entities.ResourceLock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ResourceLockRepository extends JpaRepository<ResourceLock, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from ResourceLock l where l.name = :name")
    Optional<ResourceLock> lockByName(@Param("name") String name);
}
