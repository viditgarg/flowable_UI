package org.ny.its.flowablepoc.util;

import lombok.NonNull;

public final class ProcessFlowConstants {

    // HTML View pages
    public static final String REDIRECT_CASE_HOME = "redirect:/case/home";
    public static final String CASE_BASE_URL = "http://localhost:9090/api";
    public static final String TENANT_BASE_URL = "http://localhost:9090/api/tenant";

    public static final String SERVICE_REFERENCE_DATA_URL = CASE_BASE_URL + "/reference/";// "http://localhost:9090/api/reference/";
    public static final String SERVICE_PROCESSES_URL = CASE_BASE_URL + "/cases/processes";
    public static final String SERVICE_TASKS_URL = CASE_BASE_URL + "/cases/tasks";
    public static final String SERVICE_BASE_URL = CASE_BASE_URL + "/cases";

    public static final String REDIRECT_EECM_CASE_HOME = "redirect:/eecm/cases";
    public static final String REDIRECT_FM_CASE_HOME = "redirect:/fm/cases";
    public static final String REDIRECT_CASE_HOME_DEFAULT = "redirect:/ui/home";

    // Prevent instantiation
    private ProcessFlowConstants() {
    }

    // Process IDs
    public static final String CASE_REGISTRATION_V5 = "case_regV8";
    public static final String CASE_CREATION_PROCESS = "caseCreationProcess";

    // Task Keys
    public static final String CASE_DETAILS_TASK = "caseDetailsTask";
    public static final String SSN_MANUAL_TASK = "ssnManualTask";
    public static final String DOCCS_MANUAL_TASK = "doccsManualTask";
    public static final String REVIEW_INCARCERATION_TASK = "reviewIncarcerationTask";
    public static final String FINAL_REVIEW_TASK = "finalReviewTask";
    public static final String ADDRESS_REVIEW_TASK = "addressReviewTask";
    public static final String ADDRESS_ENTRY_TASK = "addressEntryTask";
    public static final String ISSUES_REVIEW_TASK = "reviewIssuesTask";

    // Process Variables
    public static final String INCARCERATION_STATUS = "incarcerationStatus";
    public static final String SSN_RESPONSE = "ssnResponse";
    public static final String DOCCS_RESPONSE = "doccsResponse";

    // Response Variable Values
    public static final String YES = "Yes";
    public static final String NO = "No";
    public static final String INVALID = "Invalid";

    public static final Boolean TRUE = Boolean.TRUE;
    public static final Boolean FALSE = Boolean.FALSE;

    // Status values
    public static final String STATUS_INCARCERATED = "Incarcerated";
    public static final String STATUS_NOT_INCARCERATED = "Not Incarcerated";
    public static final String STATUS_ON_PAROLE = "On Parole";

    // Static Fields
    public static final String FIRST_NAME = "firstName";
    public static final String LAST_NAME = "lastName";
    public static final String GENDER = "gender";
    public static final String DATE_OF_BIRTH = "dateOfBirth";
    public static final String SSN = "ssn";

    public static final String STREET = "street";
    public static final String CITY = "city";
    public static final String STATE = "state";
    public static final String POSTAL_CODE = "postalCode";
    public static final String UPDATED_POSTAL_CODE = "updatePostalCode";

    public static final String ATTRIBUTE_NAME_PROCESSES = "processes";
    public static final String ATTRIBUTE_NAME_TASKS = "tasks";
    public static final String ATTRIBUTE_NAME_GENDERS = "genders";
    public static final String ATTRIBUTE_NAME_PERSON = "person";
    public static final String ATTRIBUTE_NAME_INCARCERATION_OPTIONS = "incarcerationOptions";

    // Application Ids
    public static final String EECM_APP_ID = "EECM_APP";
    public static final String CASE_APP_ID = "CASE_APP";
    public static final String FM_APP_ID = "FM_APP";

}
