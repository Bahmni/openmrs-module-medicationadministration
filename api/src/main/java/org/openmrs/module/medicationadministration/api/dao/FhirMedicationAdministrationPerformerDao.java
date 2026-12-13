package org.openmrs.module.medicationadministration.api.dao;

import org.openmrs.annotation.Authorized;
import org.openmrs.module.fhir2.api.dao.FhirDao;
import org.openmrs.module.medicationadministration.model.MedicationAdministrationPerformer;
import org.openmrs.module.medicationadministration.api.util.PrivilegeConstants;

import javax.annotation.Nonnull;

public interface FhirMedicationAdministrationPerformerDao extends FhirDao<MedicationAdministrationPerformer> {

    @Override
    @Authorized(PrivilegeConstants.GET_MEDICATION_ADMINISTRATIONS)
    MedicationAdministrationPerformer get(@Nonnull String uuid);
}
