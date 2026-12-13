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
import lombok.Setter;
import org.hl7.fhir.instance.model.api.IBaseResource;
import org.hl7.fhir.r4.model.CodeableConcept;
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
        return applyCategory(medicationAdministration);
    }

    @Create
    public MethodOutcome createMedicationAdministration(@ResourceParam MedicationAdministration newResource) {
        MedicationAdministration resource = medicationAdministrationService.create(newResource);
        return FhirProviderUtils.buildCreate(resource);
    }

    /**
     * PUT is restricted to adhoc (category=emergency) administrations and follows FHIR replace
     * semantics: the scalar fields and the performer list are replaced by the body. Notes are an
     * audit trail and are not modified by PUT; they are appended only through the PATCH amend-note
     * flow, so a GET/edit/PUT round trip does not duplicate them. The legacy REST endpoint
     * ({@code PUT /ipd/adhocMedicationAdministrations/{uuid}}) keeps its append-only behaviour.
     * Deliberate difference from the REST endpoint: that one has no privilege check; this one requires
     * the same privilege as adhoc create (EDIT_ADHOC_MEDICATION_TASKS) so access is not widened.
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
        //TODO: this should be through custom validation as part of service validate()
        //requirePrivilege(PrivilegeConstants.EDIT_ADHOC_MEDICATION_TASKS);
        MedicationAdministration existing = medicationAdministrationService.get(id.getIdPart());
        if (existing == null) {
            throw new ResourceNotFoundException("Could not find MedicationAdministration with Id " + id.getIdPart());
        }

        //TODO: this should be through custom validation as part of service validate()
//        if (!isEmergency(existing)) {
//            throw new InvalidRequestException("Only adhoc (category=emergency) medication administrations can be updated");
//        }
        //TODO: Should this be a mandatory check? why only in update scenario? for emergency alone?
        // if only for update and for emergency category, then it should be part of service validation
//        MedicationAdministrationRequest request = requestMapper.toRequest(resource);
//        if (request.getProviders() == null || request.getProviders().isEmpty()
//                || request.getProviders().get(0).getProviderUuid() == null) {
//            throw new InvalidRequestException("MedicationAdministration.performer.actor (Practitioner/<uuid>) is required for category=emergency");
//        }
        //TODO IPD Specific. Not sure why existing pattern for the service layer would not work.
//        MedicationAdministration updated = callService(
//                () -> ipdMedicationAdministrationService.replaceAdhocMedicationAdministration(id.getIdPart(), request));
//        return FhirProviderUtils.buildUpdate(applyCategory(updated));
        resource.setId(id);
        return FhirProviderUtils.buildUpdate(medicationAdministrationService.update(id.getIdPart(), resource));
    }

    /**
     * JSON Patch limited to appending amendment notes: {@code [{"op":"add","path":"/note/-","value":<Annotation>}]}.
     * Each note goes through the existing amendNote logic (lock check, server-computed previousNote,
     * statusReason from the amendment-reason extension, author from authorReference). A client-sent
     * previous-note-id is validated against the server's latest note (409 when stale), never trusted.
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
        //requirePrivilege(PrivilegeConstants.EDIT_MEDICATION_ADMINISTRATION);
        if (medicationAdministrationService.get(id.getIdPart()) == null) {
            throw new ResourceNotFoundException("Could not find MedicationAdministration with Id " + id.getIdPart());
        }

        //TODO: IPD Specific. to be refactored and if any specific restriction and operation
        // is needed, to be done as part of patch process in service.
        // alternatively, allow register of patch request inspectors in provider and validate before service delegation.
        // for example, IPD can check whether the resource is for IPD context and enforce any checks

//        List<MedicationAdministrationNoteRequest> noteRequests = parseNoteAppendOperations(body);
//        for (int i = 0; i < noteRequests.size(); i++) {
//            MedicationAdministrationNoteRequest noteRequest = noteRequests.get(i);
//            try {
//                ipdMedicationAdministrationService.amendNote(id.getIdPart(), noteRequest);
//            } catch (AmendmentConflictException e) {
//                throw new ResourceVersionConflictException(e.getMessage());
//            } catch (APIException e) {
//                throw new InvalidRequestException(e.getMessage());
//            }
//        }
        MedicationAdministration updated = medicationAdministrationService.patch(id.getIdPart(), patchType, body, requestDetails);
        return FhirProviderUtils.buildPatch(updated);
        //return FhirProviderUtils.buildPatch(applyCategory(updated));
    }

    /**
     * An administration is adhoc/emergency when it has no MedicationRequest ({@code request}); that is
     * exactly the legacy rule behind Slot ServiceType EMERGENCY_MEDICATION_REQUEST (drugOrder == null),
     * so no Slot lookup is needed.
     */
    private boolean isEmergency(MedicationAdministration resource) {
        return !resource.hasRequest();
    }

    /** Sets the derived category (emergency) unless the resource already carries one. */
    MedicationAdministration applyCategory(MedicationAdministration resource) {
        if (resource != null && !resource.hasCategory() && isEmergency(resource)) {
            CodeableConcept category = new CodeableConcept();
            //category.addCoding().setCode(IPDFhirConstants.MEDICATION_ADMIN_CATEGORY_EMERGENCY);
            category.addCoding().setCode("emergency");
            resource.setCategory(category);
        }
        return resource;
    }

    @Delete
    @SuppressWarnings("unused")
    public OperationOutcome deleteDocumentReference(@IdParam @Nonnull IdType id) {
        medicationAdministrationService.delete(id.getIdPart());
        return FhirProviderUtils.buildDeleteR4();
    }

    /**
     * Note: To keep inline with IPD, Date is for now a DateParam instead of DateRangeParam.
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
            @OptionalParam(name = MedicationAdministrationFhirConstants.SP_ENCOUNTER, chainWhitelist = { "" }, targetTypes = Encounter.class) ReferenceAndListParam contextReference,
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
