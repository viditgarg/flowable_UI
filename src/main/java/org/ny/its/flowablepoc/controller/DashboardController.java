package org.ny.its.flowablepoc.controller;

import static org.ny.its.flowablepoc.util.ProcessFlowConstants.*;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.ny.its.flowablepoc.dto.Person;
import org.ny.its.flowablepoc.dto.ProcessDTO;
import org.ny.its.flowablepoc.dto.TaskDTO;
import org.ny.its.flowablepoc.service.CaseService;
import org.ny.its.flowablepoc.service.UtilityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/ui")
public class DashboardController {

    private final Logger log = LoggerFactory.getLogger(DashboardController.class);

    private final RestTemplate restTemplate;
    private final UtilityService utilityService;

    @Autowired
    private CaseService caseService;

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

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        try {
            String json = mapper.writeValueAsString(person);
            log.info("Working fine OUTGOING JSON: " + json);
        } catch (Exception e) {
            e.printStackTrace();
        }

        ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
        log.info(response.getBody());
        return REDIRECT_CASE_HOME_N;

    }

    @PostMapping("/tasks/complete")
    public String completeTask(@RequestParam String taskId, Model model) {
        String view = getNextViewForm(taskId);
        Map<String, Object> variables = new HashMap<>();
        restTemplate.postForObject(utilityService.prepareTaskCompleteURL(taskId), variables, String.class);

        return view;

    }

    @SuppressWarnings("null")
    @PostMapping("/tasks/completeN")
    public String completeTaskN(@RequestParam String taskId, Model model) {
        String url = SERVICE_TASKS_URL + "/" + taskId + "/taskDefinitionKey";
        String taskDefinitionKey = restTemplate.getForObject(url, String.class);

        String view = REDIRECT_CASE_HOME_N;

        Map<String, Object> caseDetails = this.utilityService.populateCaseDetailsForValidation(taskId, model);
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

    @SuppressWarnings("null")
    @PostMapping("/case/completeSSNReview")
    public String completeSSNReview(@RequestParam String taskId,
            @ModelAttribute Person person) {
        String view = getNextViewForm(taskId);
        Map<String, Object> variables = new HashMap<>();
        variables.put("SSN_Valid", person.getUpdateSSNValid());
        restTemplate.postForObject(utilityService.prepareTaskCompleteURL(taskId), variables, String.class);

        return view;
    }

    @SuppressWarnings("null")
    @PostMapping("/case/completeIncarcerationReview")
    public String completeIncarcerationReview(@RequestParam String taskId,
            @ModelAttribute Person person) {

        log.info("Selected Incarceration Value: " + person.getUpdateIncarcerationStatus());
        // return REDIRECT_CASE_HOME_N;
        String tenantId = caseService.getTenantId(taskId);

        Map<String, Object> variables = new HashMap<>();
        variables.put("incarcerationStatus", person.getUpdateIncarcerationStatus());

        restTemplate.postForObject(utilityService.prepareTaskCompleteURL(taskId), variables, String.class);

        return utilityService.getViewForTenant(tenantId);
    }

    @SuppressWarnings("null")
    @PostMapping("/case/completeCaseReviewTask")
    public String completeCaseReviewTask(@RequestParam String taskId,
            @ModelAttribute Person person) {
        String view = getNextViewForm(taskId);
        Map<String, Object> variables = new HashMap<>();
        restTemplate.postForObject(utilityService.prepareTaskCompleteURL(taskId), variables, String.class);

        return view;
    }

    @PostMapping("/case/completeAddressTask")
    public String completeAddressTask(@RequestParam String taskId,
            @RequestParam String street,
            @RequestParam String city,
            @RequestParam String state,
            @RequestParam String postalCode,
            @RequestParam(required = false) String updatePostalCode) {

        String view = getNextViewForm(taskId);
        String url = SERVICE_TASKS_URL + "/" + taskId + "/complete-address";

        Map<String, Object> request = new HashMap<>();
        request.put(STREET, street);
        request.put(CITY, city);
        request.put(STATE, state);
        request.put(POSTAL_CODE, postalCode);
        request.put(UPDATED_POSTAL_CODE, updatePostalCode);

        restTemplate.postForObject(url, request, String.class);

        return view;
    }

    @SuppressWarnings("null")
    @PostMapping("/case/completeAddressReview")
    public String completeAddressReview(@RequestParam String taskId) {
        String view = getNextViewForm(taskId);
        Map<String, Object> variables = new HashMap<>();
        restTemplate.postForObject(utilityService.prepareTaskCompleteURL(taskId), variables, String.class);

        return view;
    }

    @SuppressWarnings("null")
    @PostMapping("/case/completeIssuesReviewTask")
    public String completeIssuesReviewTask(@RequestParam String taskId,
            @ModelAttribute Person person) {
        String view = getNextViewForm(taskId);
        Map<String, Object> variables = new HashMap<>();
        restTemplate.postForObject(utilityService.prepareTaskCompleteURL(taskId), variables, String.class);

        return view;
    }

    @PostMapping("/case/cancelReviewTask")
    public String completeIssuesReview(@RequestParam String taskId) {
        return this.getNextViewForm(taskId);
    }

    private String getNextViewForm(String taskId) {
        return this.utilityService.getViewForTenant(this.caseService.getTenantId(taskId));
    }

}
