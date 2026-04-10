package org.ny.its.flowablepoc.service;

import static org.ny.its.flowablepoc.util.ProcessFlowConstants.ATTRIBUTE_NAME_GENDERS;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.SERVICE_REFERENCE_DATA_URL;
import static org.ny.its.flowablepoc.util.ProcessFlowConstants.SERVICE_TASKS_URL;

import java.util.List;

import org.springframework.stereotype.Service;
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

}
