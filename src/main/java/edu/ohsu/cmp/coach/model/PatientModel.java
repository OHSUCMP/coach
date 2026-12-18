package edu.ohsu.cmp.coach.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

public class PatientModel {
    private static final String GENDER_EXTENSION_URL = "http://hl7.org/fhir/StructureDefinition/patient-genderIdentity";
    private static final String BIRTHSEX_EXTENSION_URL = "http://hl7.org/fhir/us/core/StructureDefinition/us-core-birthsex";

    public static final String GENDER_MALE = "male";
    public static final String GENDER_FEMALE = "female";

    public static final String BIRTHSEX_MALE = "M";
    public static final String BIRTHSEX_FEMALE = "F";

    private final Patient sourcePatient;

    private final String id;
    private final String name;
    private Long age;
    private String gender;
    private String birthSex;

    public PatientModel(Patient p) {
        this.sourcePatient = p;
        this.id = p.getId();

        String officialName = null;
        String usualName = null;
        String defaultName = null;
        if (p.hasName()) {
            defaultName = p.getNameFirstRep().getNameAsSingleString();
            for (HumanName hn : p.getName()) {
                if (officialName == null && hn.getUse() == HumanName.NameUse.OFFICIAL) {
                    officialName = buildName(hn);
                } else if (usualName == null && hn.getUse() == HumanName.NameUse.USUAL) {
                    usualName = buildName(hn);
                }
            }
        }
        if      (usualName != null)     this.name = usualName;
        else if (officialName != null)  this.name = officialName;
        else {
            this.name = defaultName;
        }

        if (p.getBirthDate() != null) {
            LocalDate start = p.getBirthDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            LocalDate stop = LocalDate.now(ZoneId.systemDefault());
            age = ChronoUnit.YEARS.between(start, stop);
        }

        if (p.hasExtension(GENDER_EXTENSION_URL)) {
            Extension ext = p.getExtensionByUrl(GENDER_EXTENSION_URL);
            CodeableConcept cc = (CodeableConcept) ext.getValue();
            if (cc.hasCoding()) {
                Coding c = cc.getCodingFirstRep();

                if (c.hasDisplay()) {
                    gender = c.getDisplay();

                } else if (c.hasCode()) {
                    gender = c.getCode();
                }
            }

            if (gender == null && cc.hasText()) {
                gender = cc.getText();
            }
        }

        if (gender == null && p.hasGender()) {
            gender = p.getGender().getDisplay();
        }

        if (p.hasExtension(BIRTHSEX_EXTENSION_URL)) {
            Extension ext = p.getExtensionByUrl(BIRTHSEX_EXTENSION_URL);
            CodeType code = (CodeType) ext.getValue();
            if (code.hasCode()) {
                birthSex = code.getCode();
            }
        }
    }

    @JsonIgnore
    public Patient getSourcePatient() {
        return sourcePatient;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Long getAge() {
        return age;
    }

    public boolean hasGender() {
        return StringUtils.isNotBlank(gender);
    }

    public String getGender() {
        return gender;
    }

    public boolean hasBirthSex() {
        return StringUtils.isNotBlank(birthSex);
    }

    public String getBirthSex() {
        return birthSex;
    }

///////////////////////////////////////////////////////////////////////////////////
// private methods
//

    private String buildName(HumanName hn) {
        if (hn != null) {
            if (hn.hasText()) {
                // if the name element has text, just use that
                return hn.getText();

            } else if (hn.hasFamily() && hn.hasGiven()) {
                // otherwise, construct it from parts, providing those exist
                return hn.getGivenAsSingleString() + " " + hn.getFamily();
            }
        }
        return null;
    }
}
