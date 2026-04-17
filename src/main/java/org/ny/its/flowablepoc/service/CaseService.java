package org.ny.its.flowablepoc.service;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestTemplate;

import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ADDRESS_ENTRY_TASK;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ADDRESS_REVIEW_TASK;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ATTRIBUTE_NAME_GENDERS;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ATTRIBUTE_NAME_INCARCERATION_OPTIONS;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ATTRIBUTE_NAME_PERSON;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.CASE_DETAILS_TASK;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.DOCCS_MANUAL_TASK;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.FINAL_REVIEW_TASK;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ISSUES_REVIEW_TASK;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.REDIRECT_EECM_CASE_HOME;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.SERVICE_REFERENCE_DATA_URL;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.SERVICE_TASKS_URL;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.SSN_MANUAL_TASK;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.TENANT_BASE_URL;

import java.util.List;
import java.util.Map;

import org.ny.its.flowablepoc.controller.FMCaseController;
import org.ny.its.flowablepoc.dto.Person;
import org.ny.its.flowablepoc.dto.ProcessDTO;
import org.ny.its.flowablepoc.dto.TaskDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class CaseService {
    private final Logger log = LoggerFactory.getLogger(FMCaseController.class);

    private final RestTemplate restTemplate;

    private final UtilityService utilityService;

    public CaseService(RestTemplate restTemplate, UtilityService utilityService) {
        this.restTemplate = restTemplate;
        this.utilityService = utilityService;
    }

    public String getTenantId(String taskId) {
        String tenantIdUrl = SERVICE_TASKS_URL + "/" + taskId + "/tenantId";
        return restTemplate.getForObject(tenantIdUrl, String.class);
    }

    public List<ProcessDTO> getAppRuningProcesses(String tenantId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("App-Id", tenantId); // EECM_APP_ID

        HttpEntity<Void> entity = new HttpEntity<>(headers);
        @SuppressWarnings("null")
        ResponseEntity<List<ProcessDTO>> processes = restTemplate.exchange(
                TENANT_BASE_URL + "/processes",
                HttpMethod.GET,
                entity,
                new ParameterizedTypeReference<List<ProcessDTO>>() {
                });
        return processes.getBody();
    }

    public List<TaskDTO> getAppPendingTasks(String tenantId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("App-Id", tenantId); // EECM_APP_ID

        HttpEntity<Void> entity = new HttpEntity<>(headers);
        @SuppressWarnings("null")
        ResponseEntity<List<TaskDTO>> tasks = restTemplate.exchange(
                TENANT_BASE_URL + "/tasks",
                HttpMethod.GET,
                entity,
                new ParameterizedTypeReference<List<TaskDTO>>() {
                });
        return tasks.getBody();
    }

    // public String newCaseRegistration(Model model) {

    // model.addAttribute(ATTRIBUTE_NAME_PERSON, new Person());
    // model.addAttribute(ATTRIBUTE_NAME_GENDERS,
    // utilityService.getReferenceDataForGenders());
    // return "newCase";
    // }

    public String reviewTask(String taskId, Model model, String tenantId) {
        String url = SERVICE_TASKS_URL + "/" + taskId + "/taskDefinitionKey";
        String taskDefinitionKey = restTemplate.getForObject(url, String.class);

        String view = null;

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
    /*
     * private final Logger log = LoggerFactory.getLogger(CaseService.class);
     * private final RuntimeService runtimeService;
     * private final TaskService taskService;
     * private final IdentityService identityService;
     * private final HistoryService historyService;
     * 
     * @Autowired
     * private PersonRepository personRepository;
     * 
     * public ProcessInstance startCaseProcess(String processKey) {
     * return runtimeService.startProcessInstanceByKey(CASE_REGISTRATION_V5);
     * }
     * 
     * public List<ProcessDTO> getRunningProcesses() {
     * List<ProcessInstance> piList =
     * runtimeService.createProcessInstanceQuery()
     * .processDefinitionKey(CASE_REGISTRATION_V5)
     * .list();
     * return piList.stream().map(
     * p -> {
     * Map<String, Object> vars =
     * runtimeService.getVariables(p.getProcessInstanceId());
     * 
     * return new ProcessDTO(
     * p.getProcessDefinitionKey(),
     * p.getProcessInstanceId(),
     * p.getProcessDefinitionName(),
     * p.getProcessDefinitionId(),
     * vars.get("firstName").toString() + " " + vars.get("lastName").toString(),
     * p.getStartTime()
     * );
     * }).toList();
     * }
     * 
     * public List<TaskDTO> getAllTasks() {
     * List<Task> tasks = taskService.createTaskQuery().list();
     * return tasks.stream().map (
     * t -> {
     * String firstName =
     * Optional.ofNullable(runtimeService.getVariable(t.getProcessInstanceId(),
     * "firstName"))
     * .map(Object::toString)
     * .orElse(null);
     * 
     * String lastName =
     * Optional.ofNullable(runtimeService.getVariable(t.getProcessInstanceId(),
     * "lastName"))
     * .map(Object::toString)
     * .orElse(null);
     * 
     * String applicantName = firstName+" "+lastName;
     * 
     * return new TaskDTO(
     * t.getId(),
     * t.getName(),
     * t.getAssignee(),
     * t.getProcessInstanceId(),
     * t.getProcessDefinitionId(),
     * t.getTaskDefinitionKey(),
     * applicantName
     * );
     * }).toList();
     * // return taskService.createTaskQuery().list();
     * }
     * 
     * public String completeTask(String taskId, Model model) {
     * Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
     * 
     * ProcessInstance processInstance =
     * runtimeService.createProcessInstanceQuery().processInstanceId(task.
     * getProcessInstanceId()).singleResult();
     * String processDefinitionKey = processInstance.getProcessDefinitionKey();
     * 
     * String nextView = "casedashboard";
     * if (processDefinitionKey != null &&
     * processDefinitionKey.equals("case_regV5")) {
     * switch (task.getTaskDefinitionKey()) {
     * case "caseDetailsTask":
     * log.info("Task Key :" + task.getTaskDefinitionKey());
     * completeCaseDetailsTask(task);
     * break;
     * default:
     * log.info(task.getTaskDefinitionKey());
     * 
     * }
     * log.info("Process def key is case_regV5 ");
     * } else {
     * log.info("Process def key is other ");
     * taskService.complete(taskId);
     * }
     * return nextView;
     * }
     * 
     * private void completeCaseDetailsTask(Task task) {
     * taskService.complete(task.getId());
     * }
     * 
     * public String cleanAllData() {
     * runtimeService.createProcessInstanceQuery()
     * .list()
     * .forEach(pi -> runtimeService.deleteProcessInstance(
     * pi.getId(), "cleanup"
     * ));
     * 
     * 
     * historyService.createHistoricProcessInstanceQuery()
     * .list()
     * .forEach(hpi -> historyService.deleteHistoricProcessInstance(hpi.getId()));
     * return "cleaned";
     * }
     * 
     * public Person getPersonData(String processInstanceId) {
     * Map<String, Object> vars = runtimeService.getVariables(processInstanceId);
     * Person person = new Person();
     * person.setFirstName(Optional.ofNullable(vars.get("firstName"))
     * .map(Object::toString)
     * .orElse(null));
     * person.setLastName(Optional.ofNullable(vars.get("lastName"))
     * .map(Object::toString)
     * .orElse(null));
     * person.setEmail(Optional.ofNullable(vars.get("email"))
     * .map(Object::toString)
     * .orElse(null));
     * ;
     * person.setGender(Optional.ofNullable(vars.get("gender"))
     * .map(Object::toString)
     * .orElse(null));
     * // SSN (null-safe)
     * person.setSsn(Optional.ofNullable(vars.get("ssn"))
     * .map(Object::toString)
     * .orElse(null));
     * 
     * // Date of Birth (null-safe)
     * person.setDateofbirth(Optional.ofNullable(vars.get("dateofbirth"))
     * .map(Object::toString)
     * .filter(s -> !s.isEmpty())
     * .map(LocalDate::parse)
     * .orElse(null));
     * person.setIncarcerationStatus(Optional.ofNullable(vars.get(
     * "incarcerationStatus"))
     * .map(Object::toString)
     * .orElse(null));
     * 
     * return person;
     * }
     * 
     * 
     * public void submitCaseRegistration(Person person) {
     * log.info("Person details: " + person);
     * PersonEntity savedPerson = null;
     * try {
     * // Try to save the person
     * savedPerson = savePersonDataIntoRepository(person);
     * log.info("Saved Person Entity ID: {}", savedPerson.getId());
     * 
     * } catch (IllegalStateException e) {
     * // Handle duplicate SSN gracefully
     * log.warn("Duplicate SSN detected: {}", person.getSsn());
     * log.warn("Message: {}", e.getMessage());
     * 
     * // You can throw a custom exception or let controller handle it
     * throw new DuplicateSsnException(e.getMessage());
     * }
     * 
     * log.info("Saved Person Entity ID: " + savedPerson.getId());
     * // Start Flowable process with reference
     * Map<String, Object> variables = new HashMap<>();
     * variables.put("caseId", savedPerson.getId());
     * variables.put("firstName", savedPerson.getFirstName());
     * variables.put("lastName", savedPerson.getLastName());
     * variables.put("ssn", savedPerson.getSsn());
     * variables.put("email", savedPerson.getEmail());
     * variables.put("gender", savedPerson.getGender());
     * variables.put("dateofbirth", savedPerson.getDateOfBirth());
     * 
     * runtimeService.startProcessInstanceByKey(CASE_REGISTRATION_V5, variables);
     * 
     * }
     * 
     * private PersonEntity savePersonDataIntoRepository(Person person) throws
     * IllegalStateException {
     * // Step 1: check if SSN already exists
     * boolean exists = personRepository.existsBySsn(person.getSsn());
     * 
     * if (exists) {
     * // SSN already exists, do NOT overwrite
     * throw new IllegalStateException(
     * "Person with SSN " + person.getSsn() + " already exists."
     * );
     * }
     * 
     * PersonEntity entity = new PersonEntity();
     * entity.setFirstName(person.getFirstName());
     * entity.setLastName(person.getLastName());
     * entity.setEmail(person.getEmail());
     * entity.setGender(person.getGender());
     * entity.setSsn(person.getSsn());
     * entity.setDateOfBirth(person.getDateofbirth());
     * entity.setStatus("IN_PROGRESS");
     * 
     * return personRepository.save(entity);
     * }
     */
}
