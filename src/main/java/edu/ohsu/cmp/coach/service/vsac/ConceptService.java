package edu.ohsu.cmp.coach.service.vsac;

import edu.ohsu.cmp.coach.entity.vsac.Concept;
import edu.ohsu.cmp.coach.repository.vsac.ConceptRepository;
import edu.ohsu.cmp.coach.service.AbstractService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ConceptService extends AbstractService {
    @Autowired
    private ConceptRepository repository;

    public Concept getConcept(String code, String codeSystem, String codeSystemVersion) {
        return repository.findConcept(code, codeSystem, codeSystemVersion);
    }

    public List<String> getDistinctRxNormCodes() {
        return repository.findDistinctRxNormCodes();
    }
}
