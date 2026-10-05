# holos_sdk.LiveCallControllerApi

All URIs are relative to *http://localhost:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**accept**](LiveCallControllerApi.md#accept) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/accept | 
[**live_call**](LiveCallControllerApi.md#live_call) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/live | 
[**live_calls**](LiveCallControllerApi.md#live_calls) | **GET** /api/v1/tenants/{tenantId}/calls/live | 
[**resume**](LiveCallControllerApi.md#resume) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/resume | 
[**stream**](LiveCallControllerApi.md#stream) | **GET** /api/v1/tenants/{tenantId}/calls/stream | 
[**takeover**](LiveCallControllerApi.md#takeover) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/takeover | 
[**transfer**](LiveCallControllerApi.md#transfer) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/transfer | 


# **accept**
> LiveCallView accept(tenant_id, session_id, operator=operator)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.live_call_view import LiveCallView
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
    api_instance = holos_sdk.LiveCallControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 
    operator = 'operator' # str |  (optional) (default to 'operator')

    try:
        api_response = api_instance.accept(tenant_id, session_id, operator=operator)
        print("The response of LiveCallControllerApi->accept:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling LiveCallControllerApi->accept: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 
 **operator** | **str**|  | [optional] [default to &#39;operator&#39;]

### Return type

[**LiveCallView**](LiveCallView.md)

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

# **live_call**
> LiveCallView live_call(tenant_id, session_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.live_call_view import LiveCallView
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
    api_instance = holos_sdk.LiveCallControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 

    try:
        api_response = api_instance.live_call(tenant_id, session_id)
        print("The response of LiveCallControllerApi->live_call:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling LiveCallControllerApi->live_call: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 

### Return type

[**LiveCallView**](LiveCallView.md)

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

# **live_calls**
> List[LiveCallView] live_calls(tenant_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.live_call_view import LiveCallView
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
    api_instance = holos_sdk.LiveCallControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 

    try:
        api_response = api_instance.live_calls(tenant_id)
        print("The response of LiveCallControllerApi->live_calls:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling LiveCallControllerApi->live_calls: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 

### Return type

[**List[LiveCallView]**](LiveCallView.md)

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

# **resume**
> LiveCallView resume(tenant_id, session_id, operator=operator)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.live_call_view import LiveCallView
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
    api_instance = holos_sdk.LiveCallControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 
    operator = 'operator' # str |  (optional) (default to 'operator')

    try:
        api_response = api_instance.resume(tenant_id, session_id, operator=operator)
        print("The response of LiveCallControllerApi->resume:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling LiveCallControllerApi->resume: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 
 **operator** | **str**|  | [optional] [default to &#39;operator&#39;]

### Return type

[**LiveCallView**](LiveCallView.md)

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

# **stream**
> SseEmitter stream(tenant_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.sse_emitter import SseEmitter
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
    api_instance = holos_sdk.LiveCallControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 

    try:
        api_response = api_instance.stream(tenant_id)
        print("The response of LiveCallControllerApi->stream:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling LiveCallControllerApi->stream: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 

### Return type

[**SseEmitter**](SseEmitter.md)

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: text/event-stream

### HTTP response details

| Status code | Description | Response headers |
|-------------|-------------|------------------|
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **takeover**
> LiveCallView takeover(tenant_id, session_id, operator=operator)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.live_call_view import LiveCallView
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
    api_instance = holos_sdk.LiveCallControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 
    operator = 'operator' # str |  (optional) (default to 'operator')

    try:
        api_response = api_instance.takeover(tenant_id, session_id, operator=operator)
        print("The response of LiveCallControllerApi->takeover:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling LiveCallControllerApi->takeover: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 
 **operator** | **str**|  | [optional] [default to &#39;operator&#39;]

### Return type

[**LiveCallView**](LiveCallView.md)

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

# **transfer**
> LiveCallView transfer(tenant_id, session_id, operator=operator)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.live_call_view import LiveCallView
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
    api_instance = holos_sdk.LiveCallControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    session_id = 'session_id_example' # str | 
    operator = 'operator' # str |  (optional) (default to 'operator')

    try:
        api_response = api_instance.transfer(tenant_id, session_id, operator=operator)
        print("The response of LiveCallControllerApi->transfer:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling LiveCallControllerApi->transfer: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **session_id** | **str**|  | 
 **operator** | **str**|  | [optional] [default to &#39;operator&#39;]

### Return type

[**LiveCallView**](LiveCallView.md)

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

