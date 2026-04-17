package org.ny.its.flowablepoc.controller;

import static org.ny.its.flowablepoc.util.ProcessFlowConstants.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.ny.its.flowablepoc.dto.Person;
import org.ny.its.flowablepoc.service.CaseService;
import org.ny.its.flowablepoc.service.UtilityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestTemplate;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/eecm")
public class EecmCaseController {

    private final Logger log = LoggerFactory.getLogger(EecmCaseController.class);

    private final RestTemplate restTemplate;
    private final UtilityService utilityService;

    private final CaseService service;

    public EecmCaseController(RestTemplate restTemplate, UtilityService utilityService, CaseService service) {
        this.restTemplate = restTemplate;
        this.utilityService = utilityService;
        this.service = service;
    }

    @GetMapping("/cases")
    public String dashboard(@RequestParam(required = false) String user, Model model) {

        model.addAttribute(ATTRIBUTE_NAME_PROCESSES, service.getAppRuningProcesses(EECM_APP_ID));// processes.getBody());
        model.addAttribute(ATTRIBUTE_NAME_TASKS, service.getAppPendingTasks(EECM_APP_ID));

        return "casedashboard"; // Thymeleaf template in UI app
    }

    // This method is to prepare new case registration model objects and then
    // navigate to New Case registration page
    @GetMapping("/case/new_registration")
    public String newCaseRegistration(Model model) {

        model.addAttribute(ATTRIBUTE_NAME_PERSON, new Person());
        model.addAttribute(ATTRIBUTE_NAME_GENDERS, utilityService.getReferenceDataForGenders());
        return "eecm_NewCase";
    }

    // This method is to validate and submit new case registration data
    @PostMapping("/case/submitRegistration")
    public String submitCaseRegistration(@Valid @ModelAttribute(ATTRIBUTE_NAME_PERSON) Person person,
            BindingResult bindingResult,
            Model model) {
        if (bindingResult.hasErrors()) {
            return "/eecm/case/new_registration";
        }

        String url = TENANT_BASE_URL + "/start";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("App-Id", EECM_APP_ID); // EECM_APP_ID
        HttpEntity<Person> request = new HttpEntity<>(person, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
        log.info(response.getBody());

        return REDIRECT_EECM_CASE_HOME;
    }

    @PostMapping("/completeTask")
    public String completeEECMTask(@RequestParam String taskId, Model model) {
        String url = SERVICE_TASKS_URL + "/" + taskId + "/complete";

        // If you want to pass variables
        Map<String, Object> variables = new HashMap<>();
        variables.put("approved", true); // example

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(variables, headers);

        restTemplate.postForObject(url, request, String.class);

        return REDIRECT_EECM_CASE_HOME;
    }

    @SuppressWarnings("null")
    @PostMapping("/task/review")
    public String reviewTask(@RequestParam String taskId, Model model) {
        String url = SERVICE_TASKS_URL + "/" + taskId + "/taskDefinitionKey";
        String taskDefinitionKey = restTemplate.getForObject(url, String.class);

        String view = REDIRECT_EECM_CASE_HOME;

        Map<String, Object> caseDetails = this.utilityService.populateCaseDetailsForValidation(taskId, model);
        // Add all to model
        model.addAllAttributes(caseDetails);

        switch (taskDefinitionKey) {
            case CASE_DETAILS_TASK:
                model.addAttribute(ATTRIBUTE_NAME_GENDERS, utilityService.getReferenceDataForGenders());
                view = "eecm_validateCaseForm";
                break;
            case DOCCS_MANUAL_TASK:
                model.addAttribute(ATTRIBUTE_NAME_INCARCERATION_OPTIONS, utilityService.getIncarcerationOptions());
                view = "reviewIncarcerationForm";
                break;
            case FINAL_REVIEW_TASK:

                model.addAllAttributes(this.utilityService.populateAddressDetailsForValidation(taskId, model));
                view = "finalReviewForm";
                break;
            case SSN_MANUAL_TASK:

                @SuppressWarnings("unchecked")
                List<String> ssnOptions = restTemplate.getForObject(SERVICE_REFERENCE_DATA_URL + "ssn-validation",
                        List.class);
                model.addAttribute("ssnOptions", ssnOptions);
                view = "reviewSSNForm";
                break;
            case ISSUES_REVIEW_TASK:
                Map<String, Object> details = this.utilityService.populateCaseDetailsForValidation(taskId, model);
                model.addAttribute("person", details.get("person"));
                model.addAttribute("ssnValid", details.get("SSN_Valid")); // "true"/"false"
                model.addAttribute("incarceratedStatus", details.get("incarcerationStatus")); // e.g. "Incarcerated"
                model.addAttribute("taskId", taskId);
                view = "issuesReviewForm";
                break;
            case ADDRESS_ENTRY_TASK:
                view = "addressForm";
                break;
            case ADDRESS_REVIEW_TASK:
                // populateAddressDetails(task, model);
                Map<String, Object> addressDetails = this.utilityService.populateAddressDetailsForValidation(taskId,
                        model);
                model.addAllAttributes(addressDetails);
                view = "addressReviewForm";
                break;
            default:
                log.info("Default Switch Case, task key::" + taskDefinitionKey);

        }
        return view;
        // workflowTaskService.completeTask(taskId, processInstanceId, model);
    }

}
