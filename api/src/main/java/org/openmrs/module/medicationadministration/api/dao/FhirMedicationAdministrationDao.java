/*
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.medicationadministration.api.dao;


import org.jspecify.annotations.NonNull;
import org.openmrs.annotation.Authorized;
import org.openmrs.module.fhir2.api.dao.FhirDao;
import org.openmrs.module.fhir2.api.search.param.SearchParameterMap;
import org.openmrs.module.medicationadministration.api.util.PrivilegeConstants;
import org.openmrs.module.medicationadministration.model.MedicationAdministration;

import java.util.Collection;
import java.util.List;

public interface FhirMedicationAdministrationDao extends FhirDao<MedicationAdministration> {
    @Override
    @Authorized(PrivilegeConstants.EDIT_MEDICATION_ADMINISTRATION)
    MedicationAdministration createOrUpdate(@NonNull MedicationAdministration medicationAdministration);

    @Override
    @Authorized(PrivilegeConstants.DELETE_MEDICATION_ADMINISTRATION)
    MedicationAdministration delete(@NonNull String s);

    @Override
    @Authorized(PrivilegeConstants.GET_MEDICATION_ADMINISTRATIONS)
    MedicationAdministration get(@NonNull String s);

    @Override
    @Authorized(PrivilegeConstants.GET_MEDICATION_ADMINISTRATIONS)
    List<MedicationAdministration> get(@NonNull Collection<String> collection);

    @Override
    @Authorized(PrivilegeConstants.GET_MEDICATION_ADMINISTRATIONS)
    List<MedicationAdministration> getSearchResults(@NonNull SearchParameterMap searchParameterMap);

    @Override
    @Authorized(PrivilegeConstants.GET_MEDICATION_ADMINISTRATIONS)
    int getSearchResultsCount(@NonNull SearchParameterMap searchParameterMap);
}
