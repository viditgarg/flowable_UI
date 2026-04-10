package org.ny.its.flowablepoc.controller;

import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ADDRESS_ENTRY_TASK;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ADDRESS_REVIEW_TASK;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ATTRIBUTE_NAME_GENDERS;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ATTRIBUTE_NAME_INCARCERATION_OPTIONS;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ATTRIBUTE_NAME_PERSON;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ATTRIBUTE_NAME_PROCESSES;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ATTRIBUTE_NAME_TASKS;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.CASE_DETAILS_TASK;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.CITY;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.DOCCS_MANUAL_TASK;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.FINAL_REVIEW_TASK;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ISSUES_REVIEW_TASK;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.POSTAL_CODE;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.SERVICE_BASE_URL;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.SERVICE_PROCESSES_URL;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.SERVICE_REFERENCE_DATA_URL;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.SERVICE_TASKS_URL;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.SSN_MANUAL_TASK;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.STATE;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.STREET;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.UPDATED_POSTAL_CODE;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.ny.its.flowablepoc.dto.Person;
import org.ny.its.flowablepoc.dto.ProcessDTO;
import org.ny.its.flowablepoc.dto.TaskDTO;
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
@RequestMapping("/ui")
public class DashboardController {

    private final Logger log = LoggerFactory.getLogger(DashboardController.class);

    private final RestTemplate restTemplate;
    private final UtilityService utilityService;
    public static final String REDIRECT_CASE_HOME_N = "redirect:/ui/home";

    public DashboardController(RestTemplate restTemplate, UtilityService utilityService) {
        this.restTemplate = restTemplate;
        this.utilityService = utilityService;
    }

    @GetMapping("/home")
    public String dashboard(@RequestParam(required = false) String user, Model model) {

        // Fetch data from backend API
        List<ProcessDTO> processes = Arrays.asList(
                restTemplate.getForObject(SERVICE_PROCESSES_URL, ProcessDTO[].class));

        List<TaskDTO> tasks;
        if (user != null && !user.isEmpty()) {
            tasks = Arrays.asList(
                    restTemplate.getForObject(SERVICE_TASKS_URL + "?user=" + user, TaskDTO[].class));
        } else {
            tasks = Arrays.asList(
                    restTemplate.getForObject(SERVICE_TASKS_URL, TaskDTO[].class));
        }

        model.addAttribute(ATTRIBUTE_NAME_PROCESSES, processes);
        model.addAttribute(ATTRIBUTE_NAME_TASKS, tasks);

        return "casedashboard_N"; // Thymeleaf template in UI app
    }

    @GetMapping("/case/new_registration")
    public String newCaseRegistration(Model model) {

        model.addAttribute(ATTRIBUTE_NAME_PERSON, new Person());
        model.addAttribute(ATTRIBUTE_NAME_GENDERS, utilityService.getReferenceDataForGenders());
        return "newCase";
    }

    @PostMapping("/case/submitRegistration")
    public String submitCaseRegistration(@Valid @ModelAttribute(ATTRIBUTE_NAME_PERSON) Person person,
            BindingResult bindingResult,
            Model model) {
        if (bindingResult.hasErrors()) {
            return "/case/new_registration";
        }

        String url = SERVICE_BASE_URL + "/start";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Person> request = new HttpEntity<>(person, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
        System.out.println(response);
        return REDIRECT_CASE_HOME_N;

    }

    @PostMapping("/tasks/complete")
    public String completeTask(@RequestParam String taskId, Model model) {
        String url = SERVICE_TASKS_URL + "/" + taskId + "/complete";

        // If you want to pass variables
        Map<String, Object> variables = new HashMap<>();
        variables.put("approved", true); // example

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(variables, headers);

        restTemplate.postForObject(url, request, String.class);

        return REDIRECT_CASE_HOME_N;
    }

    @SuppressWarnings("null")
    @PostMapping("/tasks/completeN")
    public String completeTaskN(@RequestParam String taskId, Model model) {
        String url = SERVICE_TASKS_URL + "/" + taskId + "/taskDefinitionKey";
        String taskDefinitionKey = restTemplate.getForObject(url, String.class);

        String view = REDIRECT_CASE_HOME_N;

        Map<String, Object> caseDetails = populateCaseDetailsForValidation(taskId, model);
        // Add all to model
        model.addAllAttributes(caseDetails);

        switch (taskDefinitionKey) {
            case CASE_DETAILS_TASK:
                model.addAttribute(ATTRIBUTE_NAME_GENDERS, utilityService.getReferenceDataForGenders());
                view = "validateCaseForm";
                break;
            case DOCCS_MANUAL_TASK:
                model.addAttribute(ATTRIBUTE_NAME_INCARCERATION_OPTIONS, utilityService.getIncarcerationOptions());
                view = "reviewIncarcerationForm";
                break;
            case FINAL_REVIEW_TASK:

                model.addAllAttributes(populateAddressDetailsForValidation(taskId, model));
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

                Map<String, Object> details = populateCaseDetailsForValidation(taskId, model);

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
                Map<String, Object> addressDetails = populateAddressDetailsForValidation(taskId, model);
                model.addAllAttributes(addressDetails);
                view = "addressReviewForm";
                break;
            default:
                log.info("Default Switch Case, task key::" + taskDefinitionKey);

        }
        return view;
        // workflowTaskService.completeTask(taskId, processInstanceId, model);
    }

    @SuppressWarnings("null")
    @PostMapping("/case/completeSSNReview")
    public String completeSSNReview(@RequestParam String taskId,
            @ModelAttribute Person person) {

        Map<String, Object> variables = new HashMap<>();
        variables.put("SSN_Valid", person.getUpdateSSNValid());

        restTemplate.postForObject(utilityService.prepareTaskCompleteURL(taskId), variables, String.class);

        return REDIRECT_CASE_HOME_N;
    }

    @SuppressWarnings("null")
    @PostMapping("/case/completeIncarcerationReview")
    public String completeIncarcerationReview(@RequestParam String taskId,
            @ModelAttribute Person person) {

        System.out.println("Selected Incarceration Value: " + person.getUpdateIncarcerationStatus());

        Map<String, Object> variables = new HashMap<>();
        variables.put("incarcerationStatus", person.getUpdateIncarcerationStatus());

        restTemplate.postForObject(utilityService.prepareTaskCompleteURL(taskId), variables, String.class);

        return REDIRECT_CASE_HOME_N;
    }

    @SuppressWarnings("null")
    @PostMapping("/case/completeIssuesReviewTask")
    public String completeIssuesReviewTask(@RequestParam String taskId,
            @ModelAttribute Person person) {

        Map<String, Object> variables = new HashMap<>();
        restTemplate.postForObject(utilityService.prepareTaskCompleteURL(taskId), variables, String.class);

        return REDIRECT_CASE_HOME_N;
    }

    @SuppressWarnings("null")
    @PostMapping("/case/completeCaseReviewTask")
    public String completeCaseReviewTask(@RequestParam String taskId,
            @ModelAttribute Person person) {

        Map<String, Object> variables = new HashMap<>();
        restTemplate.postForObject(utilityService.prepareTaskCompleteURL(taskId), variables, String.class);

        return REDIRECT_CASE_HOME_N;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> populateCaseDetailsForValidation(String taskId, Model model) {
        String caseDetailsUrl = SERVICE_TASKS_URL + "/" + taskId + "/case-details";
        // Call case details API
        return restTemplate.getForObject(caseDetailsUrl, Map.class);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> populateAddressDetailsForValidation(String taskId, Model model) {
        String addressDetailsUrl = SERVICE_TASKS_URL + "/" + taskId + "/address-details";
        // Call case details API
        return restTemplate.getForObject(addressDetailsUrl, Map.class);
    }

    @PostMapping("/case/completeAddressTask")
    public String completeAddressTask(@RequestParam String taskId,
            @RequestParam String street,
            @RequestParam String city,
            @RequestParam String state,
            @RequestParam String postalCode,
            @RequestParam(required = false) String updatePostalCode) {

        String url = SERVICE_TASKS_URL + "/" + taskId + "/complete-address";

        Map<String, Object> request = new HashMap<>();
        request.put(STREET, street);
        request.put(CITY, city);
        request.put(STATE, state);
        request.put(POSTAL_CODE, postalCode);
        request.put(UPDATED_POSTAL_CODE, updatePostalCode);

        restTemplate.postForObject(url, request, String.class);

        return REDIRECT_CASE_HOME_N;
    }

    @SuppressWarnings("null")
    @PostMapping("/case/completeAddressReview")
    public String completeAddressReview(@RequestParam String taskId) {
        Map<String, Object> variables = new HashMap<>();
        restTemplate.postForObject(utilityService.prepareTaskCompleteURL(taskId), variables, String.class);

        return REDIRECT_CASE_HOME_N;
    }

}
