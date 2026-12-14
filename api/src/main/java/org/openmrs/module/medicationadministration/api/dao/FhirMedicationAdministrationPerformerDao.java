package org.openmrs.module.medicationadministration.api.dao;

import org.jspecify.annotations.NonNull;
import org.openmrs.annotation.Authorized;
import org.openmrs.module.fhir2.api.dao.FhirDao;
import org.openmrs.module.fhir2.api.search.param.SearchParameterMap;
import org.openmrs.module.medicationadministration.model.MedicationAdministrationPerformer;
import org.openmrs.module.medicationadministration.api.util.PrivilegeConstants;

import javax.annotation.Nonnull;
import java.util.Collection;
import java.util.List;

public interface FhirMedicationAdministrationPerformerDao extends FhirDao<MedicationAdministrationPerformer> {

    @Override
    @Authorized(PrivilegeConstants.GET_MEDICATION_ADMINISTRATIONS)
    MedicationAdministrationPerformer get(@Nonnull String uuid);

    @Override
    @Authorized(PrivilegeConstants.EDIT_MEDICATION_ADMINISTRATION)
    MedicationAdministrationPerformer createOrUpdate(@NonNull MedicationAdministrationPerformer medicationAdministrationPerformer);

    @Override
    @Authorized(PrivilegeConstants.DELETE_MEDICATION_ADMINISTRATION)
    MedicationAdministrationPerformer delete(@NonNull String s);

    @Override
    @Authorized(PrivilegeConstants.GET_MEDICATION_ADMINISTRATIONS)
    List<MedicationAdministrationPerformer> get(@NonNull Collection<String> collection);

    @Override
    @Authorized(PrivilegeConstants.GET_MEDICATION_ADMINISTRATIONS)
    List<MedicationAdministrationPerformer> getSearchResults(@NonNull SearchParameterMap searchParameterMap);

    @Override
    @Authorized(PrivilegeConstants.GET_MEDICATION_ADMINISTRATIONS)
    int getSearchResultsCount(@NonNull SearchParameterMap searchParameterMap);
}
