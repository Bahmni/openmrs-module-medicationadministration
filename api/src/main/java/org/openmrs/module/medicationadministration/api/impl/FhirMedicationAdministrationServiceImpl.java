/*
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.medicationadministration.api.impl;

import ca.uhn.fhir.rest.api.server.IBundleProvider;
import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hl7.fhir.r4.model.MedicationAdministration;
import org.jspecify.annotations.NonNull;
import org.openmrs.module.fhir2.api.impl.BaseFhirService;
import org.openmrs.module.fhir2.api.util.FhirUtils;
import org.openmrs.module.medicationadministration.api.FhirMedicationAdministrationService;
import org.openmrs.module.medicationadministration.api.dao.FhirMedicationAdministrationDao;
import org.openmrs.module.fhir2.api.search.SearchQuery;
import org.openmrs.module.fhir2.api.search.SearchQueryInclude;
import org.openmrs.module.medicationadministration.api.search.param.MedicationAdministrationSearchParams;
import org.openmrs.module.medicationadministration.api.translators.MedicationAdministrationTranslator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import javax.transaction.Transactional;

@Component
@Setter(AccessLevel.PACKAGE)
@Getter(AccessLevel.PROTECTED)
@Transactional
public class FhirMedicationAdministrationServiceImpl extends BaseFhirService<MedicationAdministration, org.openmrs.module.medicationadministration.model.MedicationAdministration> implements FhirMedicationAdministrationService {
	
	@Autowired
	private MedicationAdministrationTranslator translator;

	@Autowired
	private FhirMedicationAdministrationDao dao;

	@Autowired
	@Lazy
	private SearchQueryInclude<MedicationAdministration> searchQueryInclude;

	@Autowired
	@Lazy
	private SearchQuery<org.openmrs.module.medicationadministration.model.MedicationAdministration,MedicationAdministration,FhirMedicationAdministrationDao, MedicationAdministrationTranslator, SearchQueryInclude<MedicationAdministration>> searchQuery;

	@Override
	public IBundleProvider searchForMedicationAdministration(
	        MedicationAdministrationSearchParams medicationAdministrationSearchParams) {
		return searchQuery.getQueryResults(medicationAdministrationSearchParams.toSearchParameterMap(), dao, translator,
	    searchQueryInclude);
	}

	@Override
	public MedicationAdministration create(@NonNull MedicationAdministration newResource) {
		if (newResource == null) {
			throw new InvalidRequestException("A resource of type " + this.resourceClass.getSimpleName() + " must be supplied");
		} else {
			org.openmrs.module.medicationadministration.model.MedicationAdministration medicationAdministration = this.getTranslator().toOpenmrsType(newResource);
			this.validateObject(medicationAdministration);
			if (medicationAdministration.getUuid() == null) {
				medicationAdministration.setUuid(FhirUtils.newUuid());
			}
			return this.getTranslator().toFhirResource(this.getDao().createOrUpdate(medicationAdministration));
		}
	}

	@Override
	protected MedicationAdministration applyUpdate(org.openmrs.module.medicationadministration.model.MedicationAdministration existingObject, MedicationAdministration updatedResource) {
		org.openmrs.module.medicationadministration.model.MedicationAdministration updatedObject;
		if (existingObject != null) {
			updatedObject = this.getTranslator().toOpenmrsType(existingObject, updatedResource);
		} else {
			updatedObject = this.getTranslator().toOpenmrsType(updatedResource);
		}
		this.validateObject(updatedObject);
		return this.translator.toFhirResource(this.getDao().createOrUpdate(updatedObject));
	}
}
