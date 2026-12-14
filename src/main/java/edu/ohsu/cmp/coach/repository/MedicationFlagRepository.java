package edu.ohsu.cmp.coach.repository;

import edu.ohsu.cmp.coach.entity.MedicationFlag;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicationFlagRepository extends JpaRepository<MedicationFlag, Long> {
}
