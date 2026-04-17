package org.ny.its.flowablepoc.service;

import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ATTRIBUTE_NAME_GENDERS;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.CASE_APP_ID;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.EECM_APP_ID;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.FM_APP_ID;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.REDIRECT_CASE_HOME_DEFAULT;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.REDIRECT_EECM_CASE_HOME;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.REDIRECT_FM_CASE_HOME;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.SERVICE_REFERENCE_DATA_URL;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.SERVICE_TASKS_URL;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Service
public class UtilityService {

    private final RestTemplate restTemplate;

    public UtilityService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @SuppressWarnings("unchecked")
    public List<String> getReferenceDataForGenders() throws RestClientException {
        return restTemplate.getForObject(SERVICE_REFERENCE_DATA_URL + ATTRIBUTE_NAME_GENDERS,
                List.class);
    }

    @SuppressWarnings("unchecked")
    public List<String> getIncarcerationOptions() throws RestClientException {
        return restTemplate.getForObject(
                SERVICE_REFERENCE_DATA_URL + "incarceration-status",
                List.class);

    }

    public String prepareTaskCompleteURL(String taskId) {
        if (taskId == null) {
            throw new IllegalArgumentException("TaskId can not be null");
        }
        return SERVICE_TASKS_URL + "/" + taskId + "/complete";
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> populateCaseDetailsForValidation(String taskId, Model model) {
        String caseDetailsUrl = SERVICE_TASKS_URL + "/" + taskId + "/case-details";
        // Call case details API
        return restTemplate.getForObject(caseDetailsUrl, Map.class);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> populateAddressDetailsForValidation(String taskId, Model model) {
        String addressDetailsUrl = SERVICE_TASKS_URL + "/" + taskId + "/address-details";
        // Call case details API
        return restTemplate.getForObject(addressDetailsUrl, Map.class);
    }

    public String getViewForTenant(String tenantId) {
        String view = null;

        if (tenantId == null) // && !tenantId.equals(""))
            view = REDIRECT_CASE_HOME_DEFAULT;

        else {
            switch (tenantId) {
                case CASE_APP_ID:
                case EECM_APP_ID:
                    view = REDIRECT_EECM_CASE_HOME;
                    break;
                case FM_APP_ID:
                    view = REDIRECT_FM_CASE_HOME;
                    break;
                default:
                    view = REDIRECT_CASE_HOME_DEFAULT;
            }
        }
        return view;
    }

}
