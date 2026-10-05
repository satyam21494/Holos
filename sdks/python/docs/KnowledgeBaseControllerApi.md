# holos_sdk.KnowledgeBaseControllerApi

All URIs are relative to *http://localhost:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**create_knowledge_base**](KnowledgeBaseControllerApi.md#create_knowledge_base) | **POST** /api/v1/tenants/{tenantId}/knowledge-bases | 
[**enable_scheduled_sync**](KnowledgeBaseControllerApi.md#enable_scheduled_sync) | **POST** /api/v1/tenants/{tenantId}/knowledge-bases/{knowledgeBaseId}/sync-schedule | 
[**ingest_text**](KnowledgeBaseControllerApi.md#ingest_text) | **POST** /api/v1/tenants/{tenantId}/knowledge-bases/{knowledgeBaseId}/ingest/text | 
[**ingest_url**](KnowledgeBaseControllerApi.md#ingest_url) | **POST** /api/v1/tenants/{tenantId}/knowledge-bases/{knowledgeBaseId}/ingest/url | 
[**knowledge_base**](KnowledgeBaseControllerApi.md#knowledge_base) | **GET** /api/v1/tenants/{tenantId}/knowledge-bases/{knowledgeBaseId} | 
[**knowledge_bases**](KnowledgeBaseControllerApi.md#knowledge_bases) | **GET** /api/v1/tenants/{tenantId}/knowledge-bases | 
[**search**](KnowledgeBaseControllerApi.md#search) | **GET** /api/v1/tenants/{tenantId}/knowledge-bases/{knowledgeBaseId}/search | 


# **create_knowledge_base**
> KnowledgeBaseResponse create_knowledge_base(tenant_id, knowledge_base_create_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.knowledge_base_create_request import KnowledgeBaseCreateRequest
from holos_sdk.models.knowledge_base_response import KnowledgeBaseResponse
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
    api_instance = holos_sdk.KnowledgeBaseControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    knowledge_base_create_request = holos_sdk.KnowledgeBaseCreateRequest() # KnowledgeBaseCreateRequest | 

    try:
        api_response = api_instance.create_knowledge_base(tenant_id, knowledge_base_create_request)
        print("The response of KnowledgeBaseControllerApi->create_knowledge_base:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling KnowledgeBaseControllerApi->create_knowledge_base: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **knowledge_base_create_request** | [**KnowledgeBaseCreateRequest**](KnowledgeBaseCreateRequest.md)|  | 

### Return type

[**KnowledgeBaseResponse**](KnowledgeBaseResponse.md)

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

# **enable_scheduled_sync**
> KnowledgeBaseResponse enable_scheduled_sync(tenant_id, knowledge_base_id, enable_scheduled_sync_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.enable_scheduled_sync_request import EnableScheduledSyncRequest
from holos_sdk.models.knowledge_base_response import KnowledgeBaseResponse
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
    api_instance = holos_sdk.KnowledgeBaseControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    knowledge_base_id = 'knowledge_base_id_example' # str | 
    enable_scheduled_sync_request = holos_sdk.EnableScheduledSyncRequest() # EnableScheduledSyncRequest | 

    try:
        api_response = api_instance.enable_scheduled_sync(tenant_id, knowledge_base_id, enable_scheduled_sync_request)
        print("The response of KnowledgeBaseControllerApi->enable_scheduled_sync:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling KnowledgeBaseControllerApi->enable_scheduled_sync: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **knowledge_base_id** | **str**|  | 
 **enable_scheduled_sync_request** | [**EnableScheduledSyncRequest**](EnableScheduledSyncRequest.md)|  | 

### Return type

[**KnowledgeBaseResponse**](KnowledgeBaseResponse.md)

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

# **ingest_text**
> List[KnowledgeBaseChunkResponse] ingest_text(tenant_id, knowledge_base_id, ingest_text_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.ingest_text_request import IngestTextRequest
from holos_sdk.models.knowledge_base_chunk_response import KnowledgeBaseChunkResponse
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
    api_instance = holos_sdk.KnowledgeBaseControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    knowledge_base_id = 'knowledge_base_id_example' # str | 
    ingest_text_request = holos_sdk.IngestTextRequest() # IngestTextRequest | 

    try:
        api_response = api_instance.ingest_text(tenant_id, knowledge_base_id, ingest_text_request)
        print("The response of KnowledgeBaseControllerApi->ingest_text:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling KnowledgeBaseControllerApi->ingest_text: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **knowledge_base_id** | **str**|  | 
 **ingest_text_request** | [**IngestTextRequest**](IngestTextRequest.md)|  | 

### Return type

[**List[KnowledgeBaseChunkResponse]**](KnowledgeBaseChunkResponse.md)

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

# **ingest_url**
> List[KnowledgeBaseChunkResponse] ingest_url(tenant_id, knowledge_base_id, ingest_url_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.ingest_url_request import IngestUrlRequest
from holos_sdk.models.knowledge_base_chunk_response import KnowledgeBaseChunkResponse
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
    api_instance = holos_sdk.KnowledgeBaseControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    knowledge_base_id = 'knowledge_base_id_example' # str | 
    ingest_url_request = holos_sdk.IngestUrlRequest() # IngestUrlRequest | 

    try:
        api_response = api_instance.ingest_url(tenant_id, knowledge_base_id, ingest_url_request)
        print("The response of KnowledgeBaseControllerApi->ingest_url:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling KnowledgeBaseControllerApi->ingest_url: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **knowledge_base_id** | **str**|  | 
 **ingest_url_request** | [**IngestUrlRequest**](IngestUrlRequest.md)|  | 

### Return type

[**List[KnowledgeBaseChunkResponse]**](KnowledgeBaseChunkResponse.md)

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

# **knowledge_base**
> KnowledgeBaseResponse knowledge_base(tenant_id, knowledge_base_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.knowledge_base_response import KnowledgeBaseResponse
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
    api_instance = holos_sdk.KnowledgeBaseControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    knowledge_base_id = 'knowledge_base_id_example' # str | 

    try:
        api_response = api_instance.knowledge_base(tenant_id, knowledge_base_id)
        print("The response of KnowledgeBaseControllerApi->knowledge_base:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling KnowledgeBaseControllerApi->knowledge_base: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **knowledge_base_id** | **str**|  | 

### Return type

[**KnowledgeBaseResponse**](KnowledgeBaseResponse.md)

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

# **knowledge_bases**
> List[KnowledgeBaseResponse] knowledge_bases(tenant_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.knowledge_base_response import KnowledgeBaseResponse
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
    api_instance = holos_sdk.KnowledgeBaseControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 

    try:
        api_response = api_instance.knowledge_bases(tenant_id)
        print("The response of KnowledgeBaseControllerApi->knowledge_bases:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling KnowledgeBaseControllerApi->knowledge_bases: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 

### Return type

[**List[KnowledgeBaseResponse]**](KnowledgeBaseResponse.md)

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

# **search**
> List[KnowledgeBaseSearchResultResponse] search(tenant_id, knowledge_base_id, query, top_k=top_k)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.knowledge_base_search_result_response import KnowledgeBaseSearchResultResponse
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
    api_instance = holos_sdk.KnowledgeBaseControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    knowledge_base_id = 'knowledge_base_id_example' # str | 
    query = 'query_example' # str | 
    top_k = 5 # int |  (optional) (default to 5)

    try:
        api_response = api_instance.search(tenant_id, knowledge_base_id, query, top_k=top_k)
        print("The response of KnowledgeBaseControllerApi->search:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling KnowledgeBaseControllerApi->search: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **knowledge_base_id** | **str**|  | 
 **query** | **str**|  | 
 **top_k** | **int**|  | [optional] [default to 5]

### Return type

[**List[KnowledgeBaseSearchResultResponse]**](KnowledgeBaseSearchResultResponse.md)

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

