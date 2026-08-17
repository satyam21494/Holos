# holos_sdk.AgentControllerApi

All URIs are relative to *http://localhost:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**agent**](AgentControllerApi.md#agent) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId} | 
[**agents**](AgentControllerApi.md#agents) | **GET** /api/v1/tenants/{tenantId}/agents | 
[**create_agent**](AgentControllerApi.md#create_agent) | **POST** /api/v1/tenants/{tenantId}/agents | 
[**create_version**](AgentControllerApi.md#create_version) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions | 
[**promote**](AgentControllerApi.md#promote) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/promote | 
[**version**](AgentControllerApi.md#version) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId} | 
[**versions**](AgentControllerApi.md#versions) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/versions | 


# **agent**
> AgentDefinitionResponse agent(tenant_id, agent_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.agent_definition_response import AgentDefinitionResponse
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
    api_instance = holos_sdk.AgentControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    agent_id = 'agent_id_example' # str | 

    try:
        api_response = api_instance.agent(tenant_id, agent_id)
        print("The response of AgentControllerApi->agent:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling AgentControllerApi->agent: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 

### Return type

[**AgentDefinitionResponse**](AgentDefinitionResponse.md)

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

# **agents**
> List[AgentDefinitionResponse] agents(tenant_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.agent_definition_response import AgentDefinitionResponse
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
    api_instance = holos_sdk.AgentControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 

    try:
        api_response = api_instance.agents(tenant_id)
        print("The response of AgentControllerApi->agents:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling AgentControllerApi->agents: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 

### Return type

[**List[AgentDefinitionResponse]**](AgentDefinitionResponse.md)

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

# **create_agent**
> AgentDefinitionResponse create_agent(tenant_id, agent_definition_create_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.agent_definition_create_request import AgentDefinitionCreateRequest
from holos_sdk.models.agent_definition_response import AgentDefinitionResponse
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
    api_instance = holos_sdk.AgentControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    agent_definition_create_request = holos_sdk.AgentDefinitionCreateRequest() # AgentDefinitionCreateRequest | 

    try:
        api_response = api_instance.create_agent(tenant_id, agent_definition_create_request)
        print("The response of AgentControllerApi->create_agent:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling AgentControllerApi->create_agent: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_definition_create_request** | [**AgentDefinitionCreateRequest**](AgentDefinitionCreateRequest.md)|  | 

### Return type

[**AgentDefinitionResponse**](AgentDefinitionResponse.md)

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

# **create_version**
> AgentVersionResponse create_version(tenant_id, agent_id, agent_version_create_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.agent_version_create_request import AgentVersionCreateRequest
from holos_sdk.models.agent_version_response import AgentVersionResponse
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
    api_instance = holos_sdk.AgentControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    agent_id = 'agent_id_example' # str | 
    agent_version_create_request = holos_sdk.AgentVersionCreateRequest() # AgentVersionCreateRequest | 

    try:
        api_response = api_instance.create_version(tenant_id, agent_id, agent_version_create_request)
        print("The response of AgentControllerApi->create_version:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling AgentControllerApi->create_version: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 
 **agent_version_create_request** | [**AgentVersionCreateRequest**](AgentVersionCreateRequest.md)|  | 

### Return type

[**AgentVersionResponse**](AgentVersionResponse.md)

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

# **promote**
> AgentVersionResponse promote(tenant_id, agent_id, version_id, agent_version_promote_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.agent_version_promote_request import AgentVersionPromoteRequest
from holos_sdk.models.agent_version_response import AgentVersionResponse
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
    api_instance = holos_sdk.AgentControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    agent_id = 'agent_id_example' # str | 
    version_id = 'version_id_example' # str | 
    agent_version_promote_request = holos_sdk.AgentVersionPromoteRequest() # AgentVersionPromoteRequest | 

    try:
        api_response = api_instance.promote(tenant_id, agent_id, version_id, agent_version_promote_request)
        print("The response of AgentControllerApi->promote:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling AgentControllerApi->promote: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 
 **version_id** | **str**|  | 
 **agent_version_promote_request** | [**AgentVersionPromoteRequest**](AgentVersionPromoteRequest.md)|  | 

### Return type

[**AgentVersionResponse**](AgentVersionResponse.md)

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

# **version**
> AgentVersionResponse version(tenant_id, agent_id, version_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.agent_version_response import AgentVersionResponse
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
    api_instance = holos_sdk.AgentControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    agent_id = 'agent_id_example' # str | 
    version_id = 'version_id_example' # str | 

    try:
        api_response = api_instance.version(tenant_id, agent_id, version_id)
        print("The response of AgentControllerApi->version:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling AgentControllerApi->version: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 
 **version_id** | **str**|  | 

### Return type

[**AgentVersionResponse**](AgentVersionResponse.md)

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

# **versions**
> List[AgentVersionResponse] versions(tenant_id, agent_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.agent_version_response import AgentVersionResponse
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
    api_instance = holos_sdk.AgentControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    agent_id = 'agent_id_example' # str | 

    try:
        api_response = api_instance.versions(tenant_id, agent_id)
        print("The response of AgentControllerApi->versions:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling AgentControllerApi->versions: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 

### Return type

[**List[AgentVersionResponse]**](AgentVersionResponse.md)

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

