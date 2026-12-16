package org.openmrs.module.medicationadministration.api.providers;

import ca.uhn.fhir.rest.annotation.Create;
import ca.uhn.fhir.rest.annotation.Delete;
import ca.uhn.fhir.rest.annotation.IdParam;
import ca.uhn.fhir.rest.annotation.OptionalParam;
import ca.uhn.fhir.rest.annotation.Patch;
import ca.uhn.fhir.rest.annotation.Read;
import ca.uhn.fhir.rest.annotation.ResourceParam;
import ca.uhn.fhir.rest.annotation.Search;
import ca.uhn.fhir.rest.annotation.Update;
import ca.uhn.fhir.rest.api.MethodOutcome;
import ca.uhn.fhir.rest.api.PatchTypeEnum;
import ca.uhn.fhir.rest.api.server.IBundleProvider;
import ca.uhn.fhir.rest.api.server.RequestDetails;
import ca.uhn.fhir.rest.param.*;
import ca.uhn.fhir.rest.server.IResourceProvider;
import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import ca.uhn.fhir.rest.server.exceptions.ResourceNotFoundException;
import com.oracle.truffle.api.Option;
import lombok.Setter;
import org.hl7.fhir.instance.model.api.IBaseResource;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.IdType;
import org.hl7.fhir.r4.model.Medication;
import org.hl7.fhir.r4.model.MedicationAdministration;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.OperationOutcome;
import org.hl7.fhir.r4.model.Patient;
import org.openmrs.module.fhir2.api.annotations.R4Provider;
import org.openmrs.module.fhir2.providers.util.FhirProviderUtils;
import org.openmrs.module.medicationadministration.api.MedicationAdministrationFhirConstants;
import org.openmrs.module.medicationadministration.api.FhirMedicationAdministrationService;
import org.openmrs.module.medicationadministration.api.search.param.MedicationAdministrationSearchParams;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.Nonnull;

import static lombok.AccessLevel.PACKAGE;

@Component("medicationAdministrationFhirR4ResourceProvider")
@R4Provider
@Setter(PACKAGE)
public class MedicationAdministrationFhirResourceProvider implements IResourceProvider {

    @Autowired
    private FhirMedicationAdministrationService medicationAdministrationService;

    @Override
    public Class<? extends IBaseResource> getResourceType() {
        return MedicationAdministration.class;
    }

    @Read
    public MedicationAdministration getMedicationAdministrationByUuid(@IdParam IdType id) {
        MedicationAdministration medicationAdministration = medicationAdministrationService.get(id.getIdPart());
        if (medicationAdministration == null) {
            throw new ResourceNotFoundException("Could not find MedicationAdministration with Id " + id.getIdPart());
        }
        return medicationAdministration;
    }

    @Create
    public MethodOutcome createMedicationAdministration(@ResourceParam MedicationAdministration newResource) {
        MedicationAdministration resource = medicationAdministrationService.create(newResource);
        return FhirProviderUtils.buildCreate(resource);
    }

    /**
     * In IPD Context, any restriction in terms of update should leverage the service layer
     * and not introduce any logic based on context.
     */
    @Update
    public MethodOutcome updateMedicationAdministration(@IdParam IdType id, @ResourceParam MedicationAdministration resource) {
        if (id == null || id.getIdPart() == null) {
            throw new InvalidRequestException("id must be specified to update a MedicationAdministration");
        }
        if (resource == null) {
            throw new InvalidRequestException("A MedicationAdministration resource is required");
        }
        if (resource.hasIdElement() && resource.getIdElement().hasIdPart()
                && !id.getIdPart().equals(resource.getIdElement().getIdPart())) {
            throw new InvalidRequestException("Resource id in the body does not match the id in the URL");
        }
        if (!resource.hasStatus()) {
            throw new InvalidRequestException("MedicationAdministration.status is required");
        }
        if (!resource.hasSubject() || !resource.getSubject().hasReference()) {
            throw new InvalidRequestException("MedicationAdministration.subject (Patient/<uuid>) is required");
        }
        if (!resource.hasMedicationReference()) {
            throw new InvalidRequestException("MedicationAdministration.medicationReference (Medication/<drugUuid>) is required for category=emergency");
        }
        if (resource.hasRequest()) {
            throw new InvalidRequestException("Only adhoc (category=emergency) medication administrations can be updated");
        }
        MedicationAdministration existing = medicationAdministrationService.get(id.getIdPart());
        if (existing == null) {
            throw new ResourceNotFoundException("Could not find MedicationAdministration with Id " + id.getIdPart());
        }
        resource.setId(id);
        return FhirProviderUtils.buildUpdate(medicationAdministrationService.update(id.getIdPart(), resource));
    }

    /**
     * Default implementation of PATCH request.
     * IPD module may apply specific validation as part of patch process in service.
     * alternatively, allow register of patch request inspectors in provider and validate before service delegation.
     * for example, IPD can check whether the resource is for IPD context and enforce any checks
     */
    @Patch
    public MethodOutcome patchMedicationAdministration(@IdParam IdType id, PatchTypeEnum patchType,
            @ResourceParam String body, RequestDetails requestDetails) {
        if (id == null || id.getIdPart() == null) {
            throw new InvalidRequestException("id must be specified to patch a MedicationAdministration");
        }
        if (patchType != PatchTypeEnum.JSON_PATCH) {
            throw new InvalidRequestException("Only JSON Patch (application/json-patch+json) is supported");
        }
        //TODO: to be in service layer and also @authorized can be used
        if (medicationAdministrationService.get(id.getIdPart()) == null) {
            throw new ResourceNotFoundException("Could not find MedicationAdministration with Id " + id.getIdPart());
        }

        MedicationAdministration updated = medicationAdministrationService.patch(id.getIdPart(), patchType, body, requestDetails);
        return FhirProviderUtils.buildPatch(updated);
    }


    @Delete
    @SuppressWarnings("unused")
    public OperationOutcome deleteMedicationAdministration(@IdParam @Nonnull IdType id) {
        medicationAdministrationService.delete(id.getIdPart());
        return FhirProviderUtils.buildDeleteR4();
    }

    /**
     * TODO: To check from IPD, Date is for now a DateRangeParam instead of DateParam.
     * Needs to be refactored in IPD search first
     * @param patientReference
     * @param contextReference
     * @param status
     * @param medicationRequestReference
     * @param medicationReference
     * @param date
     * @return
     */
    @Search
    public IBundleProvider searchMedicationAdministrations(
            @OptionalParam(name = MedicationAdministration.SP_PATIENT, chainWhitelist = { "" }, targetTypes = Patient.class) ReferenceAndListParam patientReference,
            @OptionalParam(name = MedicationAdministration.SP_CONTEXT, chainWhitelist = { "" }, targetTypes = Encounter.class) ReferenceAndListParam contextReference,
            @OptionalParam(name = MedicationAdministration.SP_STATUS) TokenAndListParam status,
            @OptionalParam(name = MedicationAdministration.SP_REQUEST, chainWhitelist = {
                    "" }, targetTypes = MedicationRequest.class) ReferenceAndListParam medicationRequestReference,
            @OptionalParam(name = MedicationAdministration.SP_MEDICATION, chainWhitelist = {
                    "" }, targetTypes = Medication.class) ReferenceAndListParam medicationReference,
            @OptionalParam(name = MedicationAdministration.SP_EFFECTIVE_TIME) DateRangeParam date) {


        MedicationAdministrationSearchParams params = MedicationAdministrationSearchParams.builder()
                .patientReference(patientReference)
                .encounterReference(contextReference)
                .medicationRequestReference(medicationRequestReference)
                .medicationReference(medicationReference)
                .status(status)
                .effectiveDate(date)
                .build();
        return medicationAdministrationService.searchForMedicationAdministration(params);
    }
}
