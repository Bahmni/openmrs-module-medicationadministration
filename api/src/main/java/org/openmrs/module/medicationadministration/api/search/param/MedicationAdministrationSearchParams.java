/*
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.medicationadministration.api.search.param;

import ca.uhn.fhir.model.api.Include;
import ca.uhn.fhir.rest.param.DateRangeParam;
import ca.uhn.fhir.rest.param.ReferenceAndListParam;
import ca.uhn.fhir.rest.param.TokenAndListParam;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.openmrs.module.fhir2.FhirConstants;
import org.openmrs.module.fhir2.api.search.param.BaseResourceSearchParams;
import org.openmrs.module.fhir2.api.search.param.SearchParameterMap;
import org.openmrs.module.medicationadministration.api.MedicationAdministrationFhirConstants;

import java.util.HashSet;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class MedicationAdministrationSearchParams extends BaseResourceSearchParams {

	/**
	 * Custom search handler key for the non-standard {@code visit} search parameter. OpenMRS
	 * MedicationAdministration has no visit field, so the handler joins through encounter.visit.
	 */
	public static final String VISIT_REFERENCE_SEARCH_HANDLER = "medicationAdministration.visit";

	private ReferenceAndListParam patientReference;

	private ReferenceAndListParam encounterReference;

	/**
	 * Carried over from IPD usage. To be revisited
	 */
	private ReferenceAndListParam visitReference;

	private ReferenceAndListParam medicationRequestReference;

	private ReferenceAndListParam medicationReference;

	private ReferenceAndListParam performerReference;

	private TokenAndListParam status;

	private DateRangeParam effectiveDate;

	@Builder
	public MedicationAdministrationSearchParams(ReferenceAndListParam patientReference,
												ReferenceAndListParam encounterReference,
												ReferenceAndListParam visitReference,
												ReferenceAndListParam medicationRequestReference,
												ReferenceAndListParam medicationReference,
												ReferenceAndListParam performerReference,
                                                TokenAndListParam id, TokenAndListParam status, DateRangeParam effectiveDate,
                                                DateRangeParam lastUpdated, HashSet<Include> includes,
												HashSet<Include> revIncludes) {

		super(id, lastUpdated, null, includes, revIncludes);

		this.patientReference = patientReference;
		this.encounterReference = encounterReference;
		this.visitReference = visitReference;
		this.medicationRequestReference = medicationRequestReference;
		this.medicationReference = medicationReference;
		this.performerReference = performerReference;
		this.effectiveDate = effectiveDate;
		this.status = status;
	}

	@Override
	public SearchParameterMap toSearchParameterMap() {

		return baseSearchParameterMap().addParameter(FhirConstants.PATIENT_REFERENCE_SEARCH_HANDLER, getPatientReference())
		        .addParameter(FhirConstants.ENCOUNTER_REFERENCE_SEARCH_HANDLER, getEncounterReference())
		        .addParameter(VISIT_REFERENCE_SEARCH_HANDLER, getVisitReference())
		        .addParameter(FhirConstants.MEDICATION_REQUEST_REFERENCE_SEARCH_HANDLER, getMedicationRequestReference())
		        .addParameter(FhirConstants.MEDICATION_REFERENCE_SEARCH_HANDLER, getMedicationReference())
		        .addParameter(FhirConstants.STATUS_SEARCH_HANDLER, getStatus())
		        .addParameter(MedicationAdministrationFhirConstants.MEDICATION_ADMINISTRATION_PERFORMER_SEARCH_HANDLER, getPerformerReference())
				.addParameter(FhirConstants.DATE_RANGE_SEARCH_HANDLER, effectiveDate);

	}
}
