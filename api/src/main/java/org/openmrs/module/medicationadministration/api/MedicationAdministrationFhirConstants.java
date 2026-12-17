/*
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.medicationadministration.api;

public class MedicationAdministrationFhirConstants {
	public static final String FHIR_NAMESPACE_EXTENSION_BASE = "http://fhir.openmrs.org/ext";

	private MedicationAdministrationFhirConstants() {
	}

	public static final String MEDICATION_ADMINISTRATION_PERFORMER_SEARCH_HANDLER = "medicationAdministration.performer.search.handler";

	public static final String NOTE_PREVIOUS_NOTE_ID_EXTENSION_URL = FHIR_NAMESPACE_EXTENSION_BASE + "/medication-administration-note/previous-note-id";

	public static final String NOTE_AMENDMENT_REASON_EXTENSION_URL = FHIR_NAMESPACE_EXTENSION_BASE + "/medication-administration-note/amendment-reason";

	/**
	 * Custom search handler key for the non-standard {@code visit} search parameter. OpenMRS
	 * MedicationAdministration has no visit field, so the handler joins through encounter.visit.
	 */
	public static final String VISIT_REFERENCE_SEARCH_HANDLER = "medicationAdministration.visit";

}
