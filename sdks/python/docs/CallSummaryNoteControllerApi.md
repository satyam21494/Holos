# holos_sdk.CallSummaryNoteControllerApi

All URIs are relative to *http://localhost:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**add_note**](CallSummaryNoteControllerApi.md#add_note) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/notes | 
[**generate**](CallSummaryNoteControllerApi.md#generate) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/summary/generate | 
[**summary**](CallSummaryNoteControllerApi.md#summary) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/summary | 
[**update_summary**](CallSummaryNoteControllerApi.md#update_summary) | **PUT** /api/v1/tenants/{tenantId}/calls/{sessionId}/summary | 


# **add_note**
> CallSummaryNote add_note(tenant_id, session_id, summary_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.call_summary_note import CallSummaryNote
from holos_sdk.models.summary_request import SummaryRequest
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
    api_instance = holos_sdk.CallSummaryNoteControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 
    summary_request = holos_sdk.SummaryRequest() # SummaryRequest | 

    try:
        api_response = api_instance.add_note(tenant_id, session_id, summary_request)
        print("The response of CallSummaryNoteControllerApi->add_note:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CallSummaryNoteControllerApi->add_note: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 
 **summary_request** | [**SummaryRequest**](SummaryRequest.md)|  | 

### Return type

[**CallSummaryNote**](CallSummaryNote.md)

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: application/json
 - **Accept**: */*

### HTTP response details

| Status code | Description | Response headers |
|-------------|-------------|------------------|
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **generate**
> CallSummaryNote generate(tenant_id, session_id, author=author)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.call_summary_note import CallSummaryNote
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
    api_instance = holos_sdk.CallSummaryNoteControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 
    author = 'holos' # str |  (optional) (default to 'holos')

    try:
        api_response = api_instance.generate(tenant_id, session_id, author=author)
        print("The response of CallSummaryNoteControllerApi->generate:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CallSummaryNoteControllerApi->generate: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 
 **author** | **str**|  | [optional] [default to &#39;holos&#39;]

### Return type

[**CallSummaryNote**](CallSummaryNote.md)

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

# **summary**
> List[CallSummaryNote] summary(tenant_id, session_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.call_summary_note import CallSummaryNote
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
    api_instance = holos_sdk.CallSummaryNoteControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 

    try:
        api_response = api_instance.summary(tenant_id, session_id)
        print("The response of CallSummaryNoteControllerApi->summary:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CallSummaryNoteControllerApi->summary: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 

### Return type

[**List[CallSummaryNote]**](CallSummaryNote.md)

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

# **update_summary**
> CallSummaryNote update_summary(tenant_id, session_id, summary_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.call_summary_note import CallSummaryNote
from holos_sdk.models.summary_request import SummaryRequest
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
    api_instance = holos_sdk.CallSummaryNoteControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 
    summary_request = holos_sdk.SummaryRequest() # SummaryRequest | 

    try:
        api_response = api_instance.update_summary(tenant_id, session_id, summary_request)
        print("The response of CallSummaryNoteControllerApi->update_summary:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CallSummaryNoteControllerApi->update_summary: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 
 **summary_request** | [**SummaryRequest**](SummaryRequest.md)|  | 

### Return type

[**CallSummaryNote**](CallSummaryNote.md)

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: application/json
 - **Accept**: */*

### HTTP response details

| Status code | Description | Response headers |
|-------------|-------------|------------------|
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

