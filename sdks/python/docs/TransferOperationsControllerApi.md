# holos_sdk.TransferOperationsControllerApi

All URIs are relative to *http://localhost:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**actions**](TransferOperationsControllerApi.md#actions) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/supervision/actions | 
[**coaching**](TransferOperationsControllerApi.md#coaching) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/supervision/coaching | 
[**transfer1**](TransferOperationsControllerApi.md#transfer1) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/supervision/transfer | 
[**whisper**](TransferOperationsControllerApi.md#whisper) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/supervision/whisper | 


# **actions**
> List[SupervisorAction] actions(tenant_id, session_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.supervisor_action import SupervisorAction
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
    api_instance = holos_sdk.TransferOperationsControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 

    try:
        api_response = api_instance.actions(tenant_id, session_id)
        print("The response of TransferOperationsControllerApi->actions:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling TransferOperationsControllerApi->actions: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 

### Return type

[**List[SupervisorAction]**](SupervisorAction.md)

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

# **coaching**
> SupervisorAction coaching(tenant_id, session_id, supervisor_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.supervisor_action import SupervisorAction
from holos_sdk.models.supervisor_request import SupervisorRequest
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
    api_instance = holos_sdk.TransferOperationsControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 
    supervisor_request = holos_sdk.SupervisorRequest() # SupervisorRequest | 

    try:
        api_response = api_instance.coaching(tenant_id, session_id, supervisor_request)
        print("The response of TransferOperationsControllerApi->coaching:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling TransferOperationsControllerApi->coaching: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 
 **supervisor_request** | [**SupervisorRequest**](SupervisorRequest.md)|  | 

### Return type

[**SupervisorAction**](SupervisorAction.md)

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

# **transfer1**
> TransferResponse transfer1(tenant_id, session_id, transfer_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.transfer_request import TransferRequest
from holos_sdk.models.transfer_response import TransferResponse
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
    api_instance = holos_sdk.TransferOperationsControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 
    transfer_request = holos_sdk.TransferRequest() # TransferRequest | 

    try:
        api_response = api_instance.transfer1(tenant_id, session_id, transfer_request)
        print("The response of TransferOperationsControllerApi->transfer1:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling TransferOperationsControllerApi->transfer1: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 
 **transfer_request** | [**TransferRequest**](TransferRequest.md)|  | 

### Return type

[**TransferResponse**](TransferResponse.md)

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

# **whisper**
> SupervisorAction whisper(tenant_id, session_id, supervisor_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.supervisor_action import SupervisorAction
from holos_sdk.models.supervisor_request import SupervisorRequest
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
    api_instance = holos_sdk.TransferOperationsControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 
    supervisor_request = holos_sdk.SupervisorRequest() # SupervisorRequest | 

    try:
        api_response = api_instance.whisper(tenant_id, session_id, supervisor_request)
        print("The response of TransferOperationsControllerApi->whisper:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling TransferOperationsControllerApi->whisper: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 
 **supervisor_request** | [**SupervisorRequest**](SupervisorRequest.md)|  | 

### Return type

[**SupervisorAction**](SupervisorAction.md)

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

