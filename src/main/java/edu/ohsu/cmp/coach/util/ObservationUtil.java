package edu.ohsu.cmp.coach.util;

import edu.ohsu.cmp.coach.exception.DataException;
import edu.ohsu.cmp.coach.fhir.EncounterMatcher;
import edu.ohsu.cmp.coach.fhir.FhirConfigManager;
import edu.ohsu.cmp.coach.model.ObservationSource;
import org.hl7.fhir.r4.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Date;
import java.util.List;

public class ObservationUtil {
    private static final Logger logger = LoggerFactory.getLogger(ObservationUtil.class);

    public static ObservationSource getSourceByEncounter(Encounter encounter, FhirConfigManager fcm) {
        ObservationSource source = null;

        EncounterMatcher matcher = new EncounterMatcher(fcm);
        if      (matcher.isOfficeEncounter(encounter))  source = ObservationSource.OFFICE;
        else if (matcher.isHomeEncounter(encounter))    source = ObservationSource.HOME;    // this should remain generic HOME as a more specific source is unknown

        return source != null ?
                source :
                ObservationSource.UNKNOWN;
    }

    public static ObservationSource getBPSource(Observation bpObservation, Encounter encounter, FhirConfigManager fcm) {
        ObservationSource source = getBPSource(bpObservation, fcm);
        if (source == ObservationSource.UNKNOWN) {
            source = getSourceByEncounter(encounter, fcm);
        }
        return source;
    }

    public static ObservationSource getBPSource(Observation bpObservation, FhirConfigManager fcm) {
        ObservationSource source = null;

        if (bpObservation.hasCode()) {
            CodeableConcept code = bpObservation.getCode();

            if (FhirUtil.hasCoding(code, fcm.getBpHomeCodings()) ||
                    FhirUtil.hasHomeSettingExtension(bpObservation) ||
                    FhirUtil.hasHomeSettingCoding(code)) {
                source = ObservationSource.HOME;    // this should remain generic HOME as a more specific source is unknown

            } else if (FhirUtil.hasCoding(code, fcm.getBpOfficeCodings())) {
                source = ObservationSource.OFFICE;

            } else if (FhirUtil.hasCoding(code, fcm.getBpPanelCodings()) && bpObservation.hasComponent()) {
                // okay, so we couldn't determine the context of this Observation from its code element.  perhaps
                // if this is a panel, there may be a component that can tell us
                for (Observation.ObservationComponentComponent component : bpObservation.getComponent()) {
                    if (component.hasCode()) {
                        if (FhirUtil.hasCoding(component.getCode(), fcm.getBpHomeCodings())) {
                            source = ObservationSource.HOME;
                            break;

                        } else if (FhirUtil.hasCoding(component.getCode(), fcm.getBpOfficeCodings())) {
                            source = ObservationSource.OFFICE;
                            break;
                        }
                    }
                }
            }
        }

        return source != null ?
                source :
                ObservationSource.UNKNOWN;
    }

    // todo : getPulseSource doesn't have an implementation that takes Encounter as a parameter, as getBPSource
    //        functions above do.  This means that the PulseModel constructor doesn't make use of a fallback strategy
    //        in the way that BloodPressureModel does, and this should be updated

    public static ObservationSource getPulseSource(Observation pulseObservation) {
        return FhirUtil.hasHomeSettingExtension(pulseObservation) ||
                (pulseObservation.hasCode() && FhirUtil.hasHomeSettingCoding(pulseObservation.getCode())) ?
                ObservationSource.HOME :    // this should remain generic HOME as a more specific source is unknown
                ObservationSource.UNKNOWN;
    }

    public static boolean hasReadingDate(Observation observation) {
        if (observation == null) return false;
        // note : HAPI's hasEffectiveXXX() (and Period's hasStart() / hasEnd()) functions only check that an element
        //        exists, not that it contains a value (e.g. it may only have a data-absent-reason extension)
        return (observation.hasEffectiveDateTimeType() && observation.getEffectiveDateTimeType().hasValue()) ||
                (observation.hasEffectiveInstantType() && observation.getEffectiveInstantType().hasValue()) ||
                (observation.hasEffectivePeriod() && (observation.getEffectivePeriod().getEnd() != null || observation.getEffectivePeriod().getStart() != null));
    }

    public static Date getReadingDate(Observation observation) throws DataException {
        if (observation.hasEffectiveDateTimeType() && observation.getEffectiveDateTimeType().hasValue()) {
            return observation.getEffectiveDateTimeType().getValue(); //.getTime();

        } else if (observation.hasEffectiveInstantType() && observation.getEffectiveInstantType().hasValue()) {
            return observation.getEffectiveInstantType().getValue(); //.getTime();

        } else if (observation.hasEffectivePeriod() && observation.getEffectivePeriod().getEnd() != null) {
            return observation.getEffectivePeriod().getEnd(); //.getTime();

        } else if (observation.hasEffectivePeriod() && observation.getEffectivePeriod().getStart() != null) {
            return observation.getEffectivePeriod().getStart(); //.getTime();   // ongoing Period with no end

        } else {
            throw new DataException("missing timestamp");
        }
    }

    public static Observation getMostRecentObservation(Bundle bundle) {
        return getMostRecentObservation(bundle, (List<Coding>) null);
    }

    public static Observation getMostRecentObservation(Bundle bundle, Coding coding) {
        return getMostRecentObservation(bundle, Collections.singletonList(coding));
    }

    public static Observation getMostRecentObservation(Bundle bundle, List<Coding> codingList) {
        if (bundle == null) return null;
        if ( ! bundle.hasEntry() ) return null;

        Observation mostRecentObservation = null;
        Date mostRecentReadingDate = null;

        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (entry.hasResource() && entry.getResource() instanceof Observation o) {
                try {
                    if (ObservationUtil.hasReadingDate(o)) {
                        Date readingDate = ObservationUtil.getReadingDate(o);
                        if (mostRecentReadingDate == null || readingDate.after(mostRecentReadingDate)) {
                            if (codingList == null || codingList.isEmpty() || FhirUtil.hasCoding(o.getCode(), codingList)) {
                                mostRecentObservation = o;
                                mostRecentReadingDate = readingDate;
                            }
                        }
                    }
                } catch (Exception e) {
                    logger.error("caught {} processing observation {} - {}", e.getClass().getSimpleName(), o.getId(), e.getMessage(), e);
                }
            }
        }

        return mostRecentObservation;
    }
}
