package org.openmrs.module.medicationadministration.api.dao.impl;

import org.openmrs.module.fhir2.api.dao.impl.BaseFhirDao;
import org.openmrs.module.medicationadministration.api.dao.FhirMedicationAdministrationPerformerDao;
import org.openmrs.module.medicationadministration.model.MedicationAdministrationPerformer;
import org.springframework.stereotype.Component;

import javax.annotation.Nonnull;

@Component
public class FhirMedicationAdministrationPerformerDaoImpl extends BaseFhirDao<MedicationAdministrationPerformer> implements FhirMedicationAdministrationPerformerDao {

    @Override
    public MedicationAdministrationPerformer get(@Nonnull String uuid) {
        return super.get(uuid);
    }
}
