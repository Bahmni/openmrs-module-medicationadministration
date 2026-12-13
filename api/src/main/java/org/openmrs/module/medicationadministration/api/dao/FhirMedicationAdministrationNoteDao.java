package org.openmrs.module.medicationadministration.api.dao;

import org.openmrs.annotation.Authorized;
import org.openmrs.module.fhir2.api.dao.FhirDao;
import org.openmrs.module.medicationadministration.model.MedicationAdministrationNote;
import org.openmrs.module.medicationadministration.api.util.PrivilegeConstants;

import javax.annotation.Nonnull;

public interface FhirMedicationAdministrationNoteDao extends FhirDao<MedicationAdministrationNote> {

    @Override
    @Authorized(PrivilegeConstants.GET_MEDICATION_ADMINISTRATIONS)
    MedicationAdministrationNote get(@Nonnull String uuid);
}
