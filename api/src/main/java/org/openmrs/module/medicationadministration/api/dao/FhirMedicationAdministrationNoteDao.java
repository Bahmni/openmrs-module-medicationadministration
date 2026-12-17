package org.openmrs.module.medicationadministration.api.dao;

import org.jspecify.annotations.NonNull;
import org.openmrs.annotation.Authorized;
import org.openmrs.module.fhir2.api.dao.FhirDao;
import org.openmrs.module.fhir2.api.search.param.SearchParameterMap;
import org.openmrs.module.medicationadministration.model.MedicationAdministrationNote;
import org.openmrs.module.medicationadministration.api.util.PrivilegeConstants;

import javax.annotation.Nonnull;
import java.util.Collection;
import java.util.List;

public interface FhirMedicationAdministrationNoteDao extends FhirDao<MedicationAdministrationNote> {

    @Override
    @Authorized(PrivilegeConstants.GET_MEDICATION_ADMINISTRATIONS)
    MedicationAdministrationNote get(@Nonnull String uuid);

    @Override
    @Authorized(PrivilegeConstants.EDIT_MEDICATION_ADMINISTRATION)
    MedicationAdministrationNote createOrUpdate(@NonNull MedicationAdministrationNote medicationAdministrationNote);

    @Override
    @Authorized(PrivilegeConstants.DELETE_MEDICATION_ADMINISTRATION)
    MedicationAdministrationNote delete(@NonNull String s);

    @Override
    @Authorized(PrivilegeConstants.GET_MEDICATION_ADMINISTRATIONS)
    List<MedicationAdministrationNote> get(@NonNull Collection<String> collection);

    @Override
    @Authorized(PrivilegeConstants.GET_MEDICATION_ADMINISTRATIONS)
    List<MedicationAdministrationNote> getSearchResults(@NonNull SearchParameterMap searchParameterMap);

    @Override
    @Authorized(PrivilegeConstants.GET_MEDICATION_ADMINISTRATIONS)
    int getSearchResultsCount(@NonNull SearchParameterMap searchParameterMap);
}
