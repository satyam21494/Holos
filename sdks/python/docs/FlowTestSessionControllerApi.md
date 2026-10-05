# holos_sdk.FlowTestSessionControllerApi

All URIs are relative to *http://localhost:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**start1**](FlowTestSessionControllerApi.md#start1) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/test-sessions | 


# **start1**
> FlowTestSessionResponse start1(tenant_id, agent_id, version_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.flow_test_session_response import FlowTestSessionResponse
from holos_sdk.rest import ApiException
from pprint import pprint

# Defining the host is optional and defaults to http://localhost:8080
# See configuration.py for a list of all supported configuration parameters.
configuration = holos_sdk.Configuration(
    host = "http://localhost:8080"
)

# The client must configure the authentication and authorization parameters
# in accordance with the API server security policy.
# Examples for each auth method are provided below, use the example that
# satisfies your auth use case.

# Configure HTTP basic authorization: basicAuth
configuration = holos_sdk.Configuration(
    username = os.environ["USERNAME"],
    password = os.environ["PASSWORD"]
)

# Enter a context with an instance of the API client
with holos_sdk.ApiClient(configuration) as api_client:
    # Create an instance of the API class
    api_instance = holos_sdk.FlowTestSessionControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    agent_id = 'agent_id_example' # str | 
    version_id = 'version_id_example' # str | 

    try:
        api_response = api_instance.start1(tenant_id, agent_id, version_id)
        print("The response of FlowTestSessionControllerApi->start1:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling FlowTestSessionControllerApi->start1: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 
 **version_id** | **str**|  | 

### Return type

[**FlowTestSessionResponse**](FlowTestSessionResponse.md)

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: */*

### HTTP response details

| Status code | Description | Response headers |
|-------------|-------------|------------------|
**201** | Created |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

