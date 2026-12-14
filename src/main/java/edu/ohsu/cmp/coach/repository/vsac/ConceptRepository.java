package edu.ohsu.cmp.coach.repository.vsac;

import edu.ohsu.cmp.coach.entity.vsac.Concept;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ConceptRepository extends JpaRepository<Concept, Long> {

    @Query("select c from Concept c where c.code=:code and c.codeSystem=:codeSystem and c.codeSystemVersion=:version")
    Concept findConcept(String code, String codeSystem, String version);

    @Query("select distinct c.code from Concept c where c.codeSystem='2.16.840.1.113883.6.88'")
    List<String> findDistinctRxNormCodes();
}
