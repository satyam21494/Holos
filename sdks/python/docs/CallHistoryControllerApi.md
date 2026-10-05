# holos_sdk.CallHistoryControllerApi

All URIs are relative to *http://localhost:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**call**](CallHistoryControllerApi.md#call) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId} | 
[**calls**](CallHistoryControllerApi.md#calls) | **GET** /api/v1/tenants/{tenantId}/calls | 
[**export**](CallHistoryControllerApi.md#export) | **GET** /api/v1/tenants/{tenantId}/calls/export | 
[**transcript**](CallHistoryControllerApi.md#transcript) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/transcript | 
[**usage**](CallHistoryControllerApi.md#usage) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/usage | 


# **call**
> CallListRowResponse call(tenant_id, session_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.call_list_row_response import CallListRowResponse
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
    api_instance = holos_sdk.CallHistoryControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 

    try:
        api_response = api_instance.call(tenant_id, session_id)
        print("The response of CallHistoryControllerApi->call:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CallHistoryControllerApi->call: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 

### Return type

[**CallListRowResponse**](CallListRowResponse.md)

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

# **calls**
> CallListPageResponse calls(tenant_id, status=status, intent=intent, agent_version_id=agent_version_id, var_from=var_from, to=to, query=query, page=page, size=size)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.call_list_page_response import CallListPageResponse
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
    api_instance = holos_sdk.CallHistoryControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    status = 'status_example' # str |  (optional)
    intent = 'intent_example' # str |  (optional)
    agent_version_id = 'agent_version_id_example' # str |  (optional)
    var_from = '2013-10-20T19:20:30+01:00' # datetime |  (optional)
    to = '2013-10-20T19:20:30+01:00' # datetime |  (optional)
    query = 'query_example' # str |  (optional)
    page = 0 # int |  (optional) (default to 0)
    size = 50 # int |  (optional) (default to 50)

    try:
        api_response = api_instance.calls(tenant_id, status=status, intent=intent, agent_version_id=agent_version_id, var_from=var_from, to=to, query=query, page=page, size=size)
        print("The response of CallHistoryControllerApi->calls:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CallHistoryControllerApi->calls: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **status** | **str**|  | [optional] 
 **intent** | **str**|  | [optional] 
 **agent_version_id** | **str**|  | [optional] 
 **var_from** | **datetime**|  | [optional] 
 **to** | **datetime**|  | [optional] 
 **query** | **str**|  | [optional] 
 **page** | **int**|  | [optional] [default to 0]
 **size** | **int**|  | [optional] [default to 50]

### Return type

[**CallListPageResponse**](CallListPageResponse.md)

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

# **export**
> bytearray export(tenant_id, status=status, intent=intent, agent_version_id=agent_version_id, var_from=var_from, to=to, query=query)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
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
    api_instance = holos_sdk.CallHistoryControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    status = 'status_example' # str |  (optional)
    intent = 'intent_example' # str |  (optional)
    agent_version_id = 'agent_version_id_example' # str |  (optional)
    var_from = '2013-10-20T19:20:30+01:00' # datetime |  (optional)
    to = '2013-10-20T19:20:30+01:00' # datetime |  (optional)
    query = 'query_example' # str |  (optional)

    try:
        api_response = api_instance.export(tenant_id, status=status, intent=intent, agent_version_id=agent_version_id, var_from=var_from, to=to, query=query)
        print("The response of CallHistoryControllerApi->export:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CallHistoryControllerApi->export: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **status** | **str**|  | [optional] 
 **intent** | **str**|  | [optional] 
 **agent_version_id** | **str**|  | [optional] 
 **var_from** | **datetime**|  | [optional] 
 **to** | **datetime**|  | [optional] 
 **query** | **str**|  | [optional] 

### Return type

**bytearray**

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: text/csv

### HTTP response details

| Status code | Description | Response headers |
|-------------|-------------|------------------|
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **transcript**
> TranscriptResponse transcript(tenant_id, session_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.transcript_response import TranscriptResponse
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
    api_instance = holos_sdk.CallHistoryControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 

    try:
        api_response = api_instance.transcript(tenant_id, session_id)
        print("The response of CallHistoryControllerApi->transcript:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CallHistoryControllerApi->transcript: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 

### Return type

[**TranscriptResponse**](TranscriptResponse.md)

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

# **usage**
> UsageBreakdownResponse usage(tenant_id, session_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.usage_breakdown_response import UsageBreakdownResponse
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
    api_instance = holos_sdk.CallHistoryControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 

    try:
        api_response = api_instance.usage(tenant_id, session_id)
        print("The response of CallHistoryControllerApi->usage:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CallHistoryControllerApi->usage: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 

### Return type

[**UsageBreakdownResponse**](UsageBreakdownResponse.md)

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

