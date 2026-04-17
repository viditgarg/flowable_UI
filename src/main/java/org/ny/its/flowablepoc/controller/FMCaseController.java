package org.ny.its.flowablepoc.controller;

import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ATTRIBUTE_NAME_GENDERS;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ATTRIBUTE_NAME_PERSON;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ATTRIBUTE_NAME_PROCESSES;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ATTRIBUTE_NAME_TASKS;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.EECM_APP_ID;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.FM_APP_ID;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.REDIRECT_EECM_CASE_HOME;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.REDIRECT_FM_CASE_HOME;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.TENANT_BASE_URL;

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
@RequestMapping("/fm")
public class FMCaseController {

    private final Logger log = LoggerFactory.getLogger(FMCaseController.class);

    private final RestTemplate restTemplate;
    private final UtilityService utilityService;

    private final CaseService caseService;

    public FMCaseController(RestTemplate restTemplate, UtilityService utilityService, CaseService caseService) {
        this.restTemplate = restTemplate;
        this.utilityService = utilityService;
        this.caseService = caseService;
    }

    @GetMapping("/cases")
    public String dashboard(@RequestParam(required = false) String user, Model model) {

        model.addAttribute(ATTRIBUTE_NAME_PROCESSES, caseService.getAppRuningProcesses(FM_APP_ID));// processes.getBody());
        model.addAttribute(ATTRIBUTE_NAME_TASKS, caseService.getAppPendingTasks(FM_APP_ID));

        return "fm_casedashboard"; // Thymeleaf template in UI app
    }

    // This method is to prepare new case registration model objects and then
    // navigate to New Case registration page
    @GetMapping("/case/new_registration")
    public String newCaseRegistration(Model model) {
        model.addAttribute(ATTRIBUTE_NAME_PERSON, new Person());
        model.addAttribute(ATTRIBUTE_NAME_GENDERS, utilityService.getReferenceDataForGenders());
        return "fm_NewCase";
    }

    @PostMapping("/task/review")
    public String reviewFMTask(@RequestParam String taskId, Model model) {

        return this.caseService.reviewTask(taskId, model, FM_APP_ID);
    }

    // This method is to validate and submit new case registration data
    @PostMapping("/case/submitRegistration")
    public String submitCaseRegistration(@Valid @ModelAttribute(ATTRIBUTE_NAME_PERSON) Person person,
            BindingResult bindingResult,
            Model model) {
        if (bindingResult.hasErrors()) {
            return "/fm/case/new_registration";
        }

        String url = TENANT_BASE_URL + "/start";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("App-Id", FM_APP_ID); // EECM_APP_ID
        HttpEntity<Person> request = new HttpEntity<>(person, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
        log.info(response.getBody());

        return REDIRECT_FM_CASE_HOME;
    }

}
