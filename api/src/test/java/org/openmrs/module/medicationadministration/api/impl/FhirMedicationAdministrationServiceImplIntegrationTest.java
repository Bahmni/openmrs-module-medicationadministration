package org.openmrs.module.medicationadministration.api.impl;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import org.hl7.fhir.instance.model.api.IBaseResource;
import org.hl7.fhir.r4.model.MedicationAdministration;
import org.hl7.fhir.r4.model.Reference;
import org.junit.jupiter.api.Test;
import org.openmrs.Encounter;
import org.openmrs.Patient;
import org.openmrs.api.context.Context;
import org.openmrs.module.medicationadministration.api.FhirMedicationAdministrationService;
import org.openmrs.test.jupiter.BaseModuleContextSensitiveTest;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;


class FhirMedicationAdministrationServiceImplIntegrationTest extends BaseModuleContextSensitiveTest {

    private static final String STD_DATA_XML = "org/openmrs/include/standardTestDataset.xml";
    private static final String CONCEPT_DATA_XML = "concept-data-setup.xml";

    private static final IParser r4ResourceParser = FhirContext.forR4().newJsonParser();

    @Autowired
    FhirMedicationAdministrationService medicationAdministrationService;

    @Test
    void shouldCreateMedicationAdministration() throws Exception {
        executeDataSet(STD_DATA_XML);
        executeDataSet(CONCEPT_DATA_XML);
        MedicationAdministration medicationAdministration = (MedicationAdministration) loadResourceFromFile("example-fhir-medication-administration.json");
        Patient patient = Context.getPatientService().getPatientByUuid("5946f880-b197-400b-9caa-a3c661d23041");
        Encounter savedEncounter = Context.getEncounterService().saveEncounter(buildEncounter(patient));
        medicationAdministration.setContext(new Reference().setReference("Encounter/" + savedEncounter.getUuid()));

        MedicationAdministration createdRecord = medicationAdministrationService.create(medicationAdministration);
        assertNotNull(createdRecord);
    }

    @Test
    void shouldCreateMedicationAdministrationWithOrderReference() throws Exception {
        executeDataSet(STD_DATA_XML);
        executeDataSet(CONCEPT_DATA_XML);
        MedicationAdministration medicationAdministration = (MedicationAdministration) loadResourceFromFile("example-fhir-medication-administration.json");
        Patient patient = Context.getPatientService().getPatientByUuid("5946f880-b197-400b-9caa-a3c661d23041");
        Encounter savedEncounter = Context.getEncounterService().saveEncounter(buildEncounter(patient));
        medicationAdministration.setContext(new Reference().setReference("Encounter/" + savedEncounter.getUuid()));
        medicationAdministration.setRequest(new Reference().setReference("MedicationRequest/921de0a3-05c4-444a-be03-e01b4c4b9142"));

        MedicationAdministration createdRecord = medicationAdministrationService.create(medicationAdministration);
        assertNotNull(createdRecord);
    }

    @Test
    void shouldNotCreateMedicationAdministrationForInvalidOrder() throws Exception {
        executeDataSet(STD_DATA_XML);
        executeDataSet(CONCEPT_DATA_XML);
        MedicationAdministration medicationAdministration = (MedicationAdministration) loadResourceFromFile("example-fhir-medication-administration.json");
        Patient patient = Context.getPatientService().getPatientByUuid("5946f880-b197-400b-9caa-a3c661d23041");
        Encounter savedEncounter = Context.getEncounterService().saveEncounter(buildEncounter(patient));
        medicationAdministration.setContext(new Reference().setReference("Encounter/" + savedEncounter.getUuid()));
        medicationAdministration.setRequest(new Reference("MedicationRequest/invalid"));
        InvalidRequestException ex = assertThrows(
                InvalidRequestException.class,
                () -> medicationAdministrationService.create(medicationAdministration)
        );
        assertEquals("Invalid MedicationRequest reference", ex.getMessage());
    }

    @Test
    void shouldNotCreateMedicationAdministrationForInvalidPatient() throws Exception {
        executeDataSet(STD_DATA_XML);
        executeDataSet(CONCEPT_DATA_XML);
        MedicationAdministration medicationAdministration = (MedicationAdministration) loadResourceFromFile("example-fhir-medication-administration.json");
        Patient patient = Context.getPatientService().getPatientByUuid("5946f880-b197-400b-9caa-a3c661d23041");
        Encounter savedEncounter = Context.getEncounterService().saveEncounter(buildEncounter(patient));
        medicationAdministration.setContext(new Reference().setReference("Encounter/" + savedEncounter.getUuid()));
        medicationAdministration.setSubject(new Reference().setReference("Patient/invalid"));

        InvalidRequestException ex = assertThrows(
                InvalidRequestException.class,
                () -> medicationAdministrationService.create(medicationAdministration)
        );
        assertEquals("Invalid Patient reference", ex.getMessage());
    }


    public static IBaseResource loadResourceFromFile(String filename) throws IOException {
        InputStream inputStream = FhirMedicationAdministrationServiceImplIntegrationTest.class.getClassLoader().getResourceAsStream(filename);
        if (inputStream == null) {
            throw new IllegalArgumentException("File not found in test resources: " + filename);
        }
        // Read the content of the file
        IBaseResource resource;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            resource = r4ResourceParser.parseResource(reader);
        }
        return resource;
    }

    private Encounter buildEncounter(Patient patient) {
        Encounter enc = new Encounter();
        enc.setLocation(Context.getLocationService().getLocation(1));
        enc.setEncounterType(Context.getEncounterService().getEncounterType(1));
        enc.setEncounterDatetime(new Date());
        enc.setPatient(patient);
        enc.addProvider(Context.getEncounterService().getEncounterRole(1), Context.getProviderService().getProvider(1));
        return enc;
    }

}