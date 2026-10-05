# holos_sdk.CallRecordingControllerApi

All URIs are relative to *http://localhost:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**ingest**](CallRecordingControllerApi.md#ingest) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/recordings | 
[**list1**](CallRecordingControllerApi.md#list1) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/recordings | 


# **ingest**
> CallRecordingMetadata ingest(tenant_id, session_id, recording_callback)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.call_recording_metadata import CallRecordingMetadata
from holos_sdk.models.recording_callback import RecordingCallback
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
    api_instance = holos_sdk.CallRecordingControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 
    recording_callback = holos_sdk.RecordingCallback() # RecordingCallback | 

    try:
        api_response = api_instance.ingest(tenant_id, session_id, recording_callback)
        print("The response of CallRecordingControllerApi->ingest:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CallRecordingControllerApi->ingest: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 
 **recording_callback** | [**RecordingCallback**](RecordingCallback.md)|  | 

### Return type

[**CallRecordingMetadata**](CallRecordingMetadata.md)

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: application/json
 - **Accept**: */*

### HTTP response details

| Status code | Description | Response headers |
|-------------|-------------|------------------|
**201** | Created |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **list1**
> List[CallRecordingMetadata] list1(tenant_id, session_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.call_recording_metadata import CallRecordingMetadata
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
    api_instance = holos_sdk.CallRecordingControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 

    try:
        api_response = api_instance.list1(tenant_id, session_id)
        print("The response of CallRecordingControllerApi->list1:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CallRecordingControllerApi->list1: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 

### Return type

[**List[CallRecordingMetadata]**](CallRecordingMetadata.md)

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: */*

### HTTP response details

| Status code | Description | Response headers |
|-------------|-------------|------------------|
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

