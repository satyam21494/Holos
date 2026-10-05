# holos_sdk.AgentControllerApi

All URIs are relative to *http://localhost:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**agent**](AgentControllerApi.md#agent) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId} | 
[**agents**](AgentControllerApi.md#agents) | **GET** /api/v1/tenants/{tenantId}/agents | 
[**create_agent**](AgentControllerApi.md#create_agent) | **POST** /api/v1/tenants/{tenantId}/agents | 
[**create_version**](AgentControllerApi.md#create_version) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions | 
[**promote**](AgentControllerApi.md#promote) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/promote | 
[**publish**](AgentControllerApi.md#publish) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/publish | 
[**release_history**](AgentControllerApi.md#release_history) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/release-history | 
[**review**](AgentControllerApi.md#review) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/reviews | 
[**reviews**](AgentControllerApi.md#reviews) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/reviews | 
[**rollback**](AgentControllerApi.md#rollback) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/rollback | 
[**update_draft**](AgentControllerApi.md#update_draft) | **PUT** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId} | 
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

# **publish**
> AgentVersionResponse publish(tenant_id, agent_id, version_id, agent_version_publish_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.agent_version_publish_request import AgentVersionPublishRequest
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
    agent_version_publish_request = holos_sdk.AgentVersionPublishRequest() # AgentVersionPublishRequest | 

    try:
        api_response = api_instance.publish(tenant_id, agent_id, version_id, agent_version_publish_request)
        print("The response of AgentControllerApi->publish:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling AgentControllerApi->publish: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 
 **version_id** | **str**|  | 
 **agent_version_publish_request** | [**AgentVersionPublishRequest**](AgentVersionPublishRequest.md)|  | 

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

# **release_history**
> ReleaseHistoryResponse release_history(tenant_id, agent_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.release_history_response import ReleaseHistoryResponse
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
        api_response = api_instance.release_history(tenant_id, agent_id)
        print("The response of AgentControllerApi->release_history:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling AgentControllerApi->release_history: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 

### Return type

[**ReleaseHistoryResponse**](ReleaseHistoryResponse.md)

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

# **review**
> ReviewStatusResponse review(tenant_id, agent_id, version_id, review_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.review_request import ReviewRequest
from holos_sdk.models.review_status_response import ReviewStatusResponse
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
    review_request = holos_sdk.ReviewRequest() # ReviewRequest | 

    try:
        api_response = api_instance.review(tenant_id, agent_id, version_id, review_request)
        print("The response of AgentControllerApi->review:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling AgentControllerApi->review: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 
 **version_id** | **str**|  | 
 **review_request** | [**ReviewRequest**](ReviewRequest.md)|  | 

### Return type

[**ReviewStatusResponse**](ReviewStatusResponse.md)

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

# **reviews**
> ReviewStatusResponse reviews(tenant_id, agent_id, version_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.review_status_response import ReviewStatusResponse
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
        api_response = api_instance.reviews(tenant_id, agent_id, version_id)
        print("The response of AgentControllerApi->reviews:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling AgentControllerApi->reviews: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 
 **version_id** | **str**|  | 

### Return type

[**ReviewStatusResponse**](ReviewStatusResponse.md)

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

# **rollback**
> RollbackResponse rollback(tenant_id, agent_id, version_id, rollback_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.rollback_request import RollbackRequest
from holos_sdk.models.rollback_response import RollbackResponse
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
    rollback_request = holos_sdk.RollbackRequest() # RollbackRequest | 

    try:
        api_response = api_instance.rollback(tenant_id, agent_id, version_id, rollback_request)
        print("The response of AgentControllerApi->rollback:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling AgentControllerApi->rollback: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 
 **version_id** | **str**|  | 
 **rollback_request** | [**RollbackRequest**](RollbackRequest.md)|  | 

### Return type

[**RollbackResponse**](RollbackResponse.md)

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

# **update_draft**
> AgentVersionResponse update_draft(tenant_id, agent_id, version_id, agent_version_update_request, if_match=if_match)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.agent_version_response import AgentVersionResponse
from holos_sdk.models.agent_version_update_request import AgentVersionUpdateRequest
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
    agent_version_update_request = holos_sdk.AgentVersionUpdateRequest() # AgentVersionUpdateRequest | 
    if_match = 'if_match_example' # str |  (optional)

    try:
        api_response = api_instance.update_draft(tenant_id, agent_id, version_id, agent_version_update_request, if_match=if_match)
        print("The response of AgentControllerApi->update_draft:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling AgentControllerApi->update_draft: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **agent_id** | **str**|  | 
 **version_id** | **str**|  | 
 **agent_version_update_request** | [**AgentVersionUpdateRequest**](AgentVersionUpdateRequest.md)|  | 
 **if_match** | **str**|  | [optional] 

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

