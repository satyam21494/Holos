# holos_sdk.VibeFlowStudioControllerApi

All URIs are relative to *http://localhost:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**apply**](VibeFlowStudioControllerApi.md#apply) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations/{generationId}/apply | 
[**generate1**](VibeFlowStudioControllerApi.md#generate1) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations | 
[**get2**](VibeFlowStudioControllerApi.md#get2) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations/{generationId} | 
[**list2**](VibeFlowStudioControllerApi.md#list2) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations | 
[**reject**](VibeFlowStudioControllerApi.md#reject) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations/{generationId}/reject | 


# **apply**
> VibeFlowApplyResponse apply(tenant_id, agent_id, generation_id, vibe_flow_apply_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.vibe_flow_apply_request import VibeFlowApplyRequest
from holos_sdk.models.vibe_flow_apply_response import VibeFlowApplyResponse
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
    api_instance = holos_sdk.VibeFlowStudioControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    agent_id = 'agent_id_example' # str | 
    generation_id = 'generation_id_example' # str | 
    vibe_flow_apply_request = holos_sdk.VibeFlowApplyRequest() # VibeFlowApplyRequest | 

    try:
        api_response = api_instance.apply(tenant_id, agent_id, generation_id, vibe_flow_apply_request)
        print("The response of VibeFlowStudioControllerApi->apply:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling VibeFlowStudioControllerApi->apply: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 
 **generation_id** | **str**|  | 
 **vibe_flow_apply_request** | [**VibeFlowApplyRequest**](VibeFlowApplyRequest.md)|  | 

### Return type

[**VibeFlowApplyResponse**](VibeFlowApplyResponse.md)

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

# **generate1**
> VibeFlowGenerationResponse generate1(tenant_id, agent_id, vibe_flow_generate_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.vibe_flow_generate_request import VibeFlowGenerateRequest
from holos_sdk.models.vibe_flow_generation_response import VibeFlowGenerationResponse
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
    api_instance = holos_sdk.VibeFlowStudioControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    agent_id = 'agent_id_example' # str | 
    vibe_flow_generate_request = holos_sdk.VibeFlowGenerateRequest() # VibeFlowGenerateRequest | 

    try:
        api_response = api_instance.generate1(tenant_id, agent_id, vibe_flow_generate_request)
        print("The response of VibeFlowStudioControllerApi->generate1:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling VibeFlowStudioControllerApi->generate1: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 
 **vibe_flow_generate_request** | [**VibeFlowGenerateRequest**](VibeFlowGenerateRequest.md)|  | 

### Return type

[**VibeFlowGenerationResponse**](VibeFlowGenerationResponse.md)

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

# **get2**
> VibeFlowGenerationResponse get2(tenant_id, agent_id, generation_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.vibe_flow_generation_response import VibeFlowGenerationResponse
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
    api_instance = holos_sdk.VibeFlowStudioControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    agent_id = 'agent_id_example' # str | 
    generation_id = 'generation_id_example' # str | 

    try:
        api_response = api_instance.get2(tenant_id, agent_id, generation_id)
        print("The response of VibeFlowStudioControllerApi->get2:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling VibeFlowStudioControllerApi->get2: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 
 **generation_id** | **str**|  | 

### Return type

[**VibeFlowGenerationResponse**](VibeFlowGenerationResponse.md)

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

# **list2**
> List[VibeFlowGenerationResponse] list2(tenant_id, agent_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.vibe_flow_generation_response import VibeFlowGenerationResponse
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
    api_instance = holos_sdk.VibeFlowStudioControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    agent_id = 'agent_id_example' # str | 

    try:
        api_response = api_instance.list2(tenant_id, agent_id)
        print("The response of VibeFlowStudioControllerApi->list2:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling VibeFlowStudioControllerApi->list2: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 

### Return type

[**List[VibeFlowGenerationResponse]**](VibeFlowGenerationResponse.md)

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

# **reject**
> VibeFlowGenerationResponse reject(tenant_id, agent_id, generation_id, vibe_flow_reject_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.vibe_flow_generation_response import VibeFlowGenerationResponse
from holos_sdk.models.vibe_flow_reject_request import VibeFlowRejectRequest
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
    api_instance = holos_sdk.VibeFlowStudioControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    agent_id = 'agent_id_example' # str | 
    generation_id = 'generation_id_example' # str | 
    vibe_flow_reject_request = holos_sdk.VibeFlowRejectRequest() # VibeFlowRejectRequest | 

    try:
        api_response = api_instance.reject(tenant_id, agent_id, generation_id, vibe_flow_reject_request)
        print("The response of VibeFlowStudioControllerApi->reject:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling VibeFlowStudioControllerApi->reject: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 
 **generation_id** | **str**|  | 
 **vibe_flow_reject_request** | [**VibeFlowRejectRequest**](VibeFlowRejectRequest.md)|  | 

### Return type

[**VibeFlowGenerationResponse**](VibeFlowGenerationResponse.md)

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

