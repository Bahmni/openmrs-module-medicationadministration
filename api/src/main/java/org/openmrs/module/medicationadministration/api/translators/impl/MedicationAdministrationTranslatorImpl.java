/*
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.medicationadministration.api.translators.impl;

import static org.apache.commons.lang3.Validate.notNull;
import static org.openmrs.module.fhir2.api.translators.impl.FhirTranslatorUtils.getLastUpdated;

import javax.annotation.Nonnull;


import lombok.AccessLevel;
import lombok.Setter;
import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.SimpleQuantity;
import org.openmrs.Encounter;
import org.openmrs.module.fhir2.api.translators.*;
import org.openmrs.module.fhir2.api.translators.impl.MedicationQuantityCodingTranslatorImpl;
import org.openmrs.module.medicationadministration.api.translators.MedicationAdministrationNoteTranslator;
import org.openmrs.module.medicationadministration.api.translators.MedicationAdministrationPerformerTranslator;
import org.openmrs.module.medicationadministration.api.translators.MedicationAdministrationTranslator;
import org.openmrs.module.medicationadministration.model.MedicationAdministrationNote;
import org.openmrs.module.medicationadministration.model.MedicationAdministration;
import org.openmrs.module.medicationadministration.model.MedicationAdministrationPerformer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@Component
@Setter(AccessLevel.PACKAGE)
public class MedicationAdministrationTranslatorImpl implements MedicationAdministrationTranslator {

	@Autowired
	private PatientReferenceTranslator patientReferenceTranslator;

	@Autowired
	private EncounterReferenceTranslator<Encounter> encounterReferenceTranslator;

	@Autowired
	private MedicationRequestReferenceTranslator medicationRequestReferenceTranslator;

	@Autowired
	private MedicationReferenceTranslator medicationReferenceTranslator;

	@Autowired
	private MedicationAdministrationPerformerTranslator medicationAdministrationPerformerTranslator;

	@Autowired
	private MedicationAdministrationNoteTranslator medicationAdministrationNoteTranslator;

	@Autowired
	private ConceptTranslator conceptTranslator;

	@Autowired
	private MedicationQuantityCodingTranslatorImpl quantityCodingTranslator;



	@Override
	public org.hl7.fhir.r4.model.MedicationAdministration toFhirResource(@Nonnull MedicationAdministration openmrsObject) {
		notNull(openmrsObject, "The MedicationAdministration object should not be null");

		org.hl7.fhir.r4.model.MedicationAdministration fhirObject = new org.hl7.fhir.r4.model.MedicationAdministration();
		fhirObject.setId(openmrsObject.getUuid());
		if (openmrsObject.getAdministeredDateTime() != null) {
			fhirObject.setEffective(new DateTimeType(openmrsObject.getAdministeredDateTime()));
		}
		fhirObject.setStatus(openmrsObject.getStatus());
		if (openmrsObject.getStatusReason() != null) {
			fhirObject.setStatusReason(Collections.singletonList(conceptTranslator.toFhirResource(openmrsObject.getStatusReason())));
		}
		if (openmrsObject.getPatient() != null) {
			fhirObject.setSubject(patientReferenceTranslator.toFhirResource(openmrsObject.getPatient()));
		}
		if (openmrsObject.getEncounter() != null) {
			fhirObject.setContext(encounterReferenceTranslator.toFhirResource(openmrsObject.getEncounter()));
		}

		if (openmrsObject.getPerformers() != null) {
			for (MedicationAdministrationPerformer openmrsMedicationAdministrationPerformer : openmrsObject.getPerformers()) {
				fhirObject.addPerformer(medicationAdministrationPerformerTranslator.toFhirResource(openmrsMedicationAdministrationPerformer));
			}
		}

		if (openmrsObject.getDrugOrder() != null) {
			fhirObject.setRequest(medicationRequestReferenceTranslator.toFhirResource(openmrsObject.getDrugOrder()));
		}

		if (openmrsObject.getDrug() != null) {
			fhirObject.setMedication(medicationReferenceTranslator.toFhirResource(openmrsObject.getDrug()));
		} else if (openmrsObject.getDrugOrder() != null && openmrsObject.getDrugOrder().getDrug() != null) {
			// FHIR requires medication[x]. Scheduled administrations do not store a drug on the
			// administration itself; the prescribed drug lives on the order, so derive it from there.
			fhirObject.setMedication(medicationReferenceTranslator.toFhirResource(openmrsObject.getDrugOrder().getDrug()));
		} else if (openmrsObject.getDrugOrder() != null && openmrsObject.getDrugOrder().getConcept() != null) {
			// Non-coded/free-text orders have no Drug; fall back to the order concept.
			fhirObject.setMedication(conceptTranslator.toFhirResource(openmrsObject.getDrugOrder().getConcept()));
		}

		org.hl7.fhir.r4.model.MedicationAdministration.MedicationAdministrationDosageComponent dosage = new org.hl7.fhir.r4.model.MedicationAdministration.MedicationAdministrationDosageComponent();
		if (openmrsObject.getDose() != null && openmrsObject.getDoseUnits() != null) {
			SimpleQuantity dose = new SimpleQuantity();
			dose.setValue(openmrsObject.getDose());
			Coding doseUnitsCoding = quantityCodingTranslator.toFhirResource(openmrsObject.getDoseUnits());
			if (doseUnitsCoding != null) {
				dose.setSystem(doseUnitsCoding.getSystem());
				dose.setCode(doseUnitsCoding.getCode());
				dose.setUnit(openmrsObject.getDoseUnits().getDisplayString());
			}
			dosage.setDose(dose);
		}
		if (openmrsObject.getRoute() != null) {
			dosage.setRoute(conceptTranslator.toFhirResource(openmrsObject.getRoute()));
		}
		if (openmrsObject.getSite() != null) {
			dosage.setSite(conceptTranslator.toFhirResource(openmrsObject.getSite()));
		}
		if (!StringUtils.isEmpty(openmrsObject.getDoseText())) {
			dosage.setText(openmrsObject.getDoseText());
		}
		fhirObject.setDosage(dosage);

		if (openmrsObject.getNotes() != null) {
			for (MedicationAdministrationNote medicationAdministrationNote : openmrsObject.getNotes()) {
				fhirObject.addNote(medicationAdministrationNoteTranslator.toFhirResource(medicationAdministrationNote));
			}
		}

		fhirObject.getMeta().setLastUpdated(getLastUpdated(openmrsObject));
		//medicationAdministration.getMeta().setVersionId(getVersionId(openmrsObject));

		if (openmrsObject.getCategory() != null) {
			fhirObject.setCategory(conceptTranslator.toFhirResource(openmrsObject.getCategory()));
		}

		return fhirObject;
	}

	@Override
	public MedicationAdministration toOpenmrsType(@Nonnull org.hl7.fhir.r4.model.MedicationAdministration fhirObject) {
		notNull(fhirObject, "The MedicationAdministration object should not be null");
		return toOpenmrsType(new MedicationAdministration(), fhirObject);
	}

	@Override
	public MedicationAdministration toOpenmrsType(
	        @Nonnull MedicationAdministration openmrsObject,
	        @Nonnull org.hl7.fhir.r4.model.MedicationAdministration fhirObject) {
		notNull(openmrsObject, "The existing Openmrs MedicationAdministration object should not be null");
		notNull(fhirObject, "The Fhir MedicationAdministration object should not be null");

		if (fhirObject.hasId()) {
			openmrsObject.setUuid(fhirObject.getIdElement().getIdPart());
		}
		if (fhirObject.hasEffectiveDateTimeType()) {
			openmrsObject.setAdministeredDateTime(fhirObject.getEffectiveDateTimeType().getValue());
		}
		if (fhirObject.hasStatus()) {
			openmrsObject.setStatus(fhirObject.getStatus());
		}
		if (fhirObject.hasStatusReason()) {
			openmrsObject.setStatusReason(conceptTranslator.toOpenmrsType(fhirObject.getStatusReason().get(0)));
		}
		if (fhirObject.hasSubject()) {
			openmrsObject.setPatient(patientReferenceTranslator.toOpenmrsType(fhirObject.getSubject()));
		}
		if (fhirObject.hasContext()) {
			openmrsObject.setEncounter(encounterReferenceTranslator.toOpenmrsType(fhirObject.getContext()));
		}
		if (fhirObject.hasPerformer()) {
			Set<MedicationAdministrationPerformer> performers = new HashSet<>();
			for (org.hl7.fhir.r4.model.MedicationAdministration.MedicationAdministrationPerformerComponent performerComponent : fhirObject.getPerformer()) {
				MedicationAdministrationPerformer performer = medicationAdministrationPerformerTranslator.toOpenmrsType(performerComponent);
				if (performer != null) {
					performers.add(performer);
				}
			}
			// The performers set uses cascade="all, delete-orphan", so the persistent collection must
			// be mutated in place; replacing the collection instance makes Hibernate throw at flush.
			if (openmrsObject.getPerformers() == null) {
				openmrsObject.setPerformers(performers);
			} else {
				openmrsObject.getPerformers().clear();
				openmrsObject.getPerformers().addAll(performers);
			}
		}

		if (fhirObject.hasRequest()) {
			openmrsObject.setDrugOrder(medicationRequestReferenceTranslator.toOpenmrsType(fhirObject.getRequest()));
		}
		//TODO verify - why not pass category and check on that basis?
		// This is quite common in clinical context - e.g. Generic vs. Brand / Formulary Substitution / Strength Adaptation
		// where a drug maybe either substituted (e.g. a generic drug was ordered) or two 250mg is given instead of 500mg
		// also in FHIR MedicationAdministration.medication is a mandatory field.
		// if ipd or any other implementation must validate the drugs to be same - then it should be done as part of validation
		// not at the translator

		// Only an adhoc administration (no MedicationRequest) stores its own drug. For a scheduled
		// administration medication[x] is derived from the order, so it must not be persisted back
		// onto the administration; medication[x] may also be a CodeableConcept, which cannot be
		// resolved to an OpenMRS Drug.
//		if (fhirObject.hasMedicationReference() && !fhirObject.hasRequest()) {
//			openmrsObject.setDrug(medicationReferenceTranslator.toOpenmrsType(fhirObject.getMedicationReference()));
//		}
		if (fhirObject.hasMedicationReference()) {
			openmrsObject.setDrug(medicationReferenceTranslator.toOpenmrsType(fhirObject.getMedicationReference()));
		} else if (openmrsObject.getDrugOrder() != null) {
			openmrsObject.setDrug(openmrsObject.getDrugOrder().getDrug());
		}

		if (fhirObject.hasDosage()) {
			org.hl7.fhir.r4.model.MedicationAdministration.MedicationAdministrationDosageComponent dosage = fhirObject.getDosage();
			if (dosage.hasDose()) {
				openmrsObject.setDose(dosage.getDose().getValue().doubleValue());
				openmrsObject.setDoseUnits(quantityCodingTranslator.toOpenmrsType(dosage.getDose()));
			}
			if (dosage.hasRoute()) {
				openmrsObject.setRoute(conceptTranslator.toOpenmrsType(dosage.getRoute()));
			}
			if (dosage.hasSite()) {
				openmrsObject.setSite(conceptTranslator.toOpenmrsType(dosage.getSite()));
			}
			if (dosage.hasText()) {
				openmrsObject.setDoseText(dosage.getText());
			}
		}
		if (fhirObject.hasNote()) {
			Set<MedicationAdministrationNote> medicationAdministrationNotes = new HashSet<>();
			for (org.hl7.fhir.r4.model.Annotation annotation : fhirObject.getNote()) {
				MedicationAdministrationNote administrationNote = medicationAdministrationNoteTranslator.toOpenmrsType(annotation);
				if (administrationNote != null) {
					medicationAdministrationNotes.add(administrationNote);
				}
			}
			openmrsObject.setNotes(medicationAdministrationNotes);
		}

		if (fhirObject.hasCategory()) {
			openmrsObject.setCategory(conceptTranslator.toOpenmrsType(fhirObject.getCategory()));
		}
		return openmrsObject;

	}
}
