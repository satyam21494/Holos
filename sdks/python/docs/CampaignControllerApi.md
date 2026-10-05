# holos_sdk.CampaignControllerApi

All URIs are relative to *http://localhost:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**add_contacts**](CampaignControllerApi.md#add_contacts) | **POST** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/contacts | 
[**create**](CampaignControllerApi.md#create) | **POST** /api/v1/tenants/{tenantId}/campaigns | 
[**get1**](CampaignControllerApi.md#get1) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId} | 
[**list**](CampaignControllerApi.md#list) | **GET** /api/v1/tenants/{tenantId}/campaigns | 
[**pause**](CampaignControllerApi.md#pause) | **POST** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/pause | 
[**progress**](CampaignControllerApi.md#progress) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/progress | 
[**start**](CampaignControllerApi.md#start) | **POST** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/start | 
[**summary1**](CampaignControllerApi.md#summary1) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/summary | 
[**targets**](CampaignControllerApi.md#targets) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/targets | 


# **add_contacts**
> Dict[str, int] add_contacts(tenant_id, campaign_id, contact_target_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.contact_target_request import ContactTargetRequest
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
    api_instance = holos_sdk.CampaignControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    campaign_id = 56 # int | 
    contact_target_request = holos_sdk.ContactTargetRequest() # ContactTargetRequest | 

    try:
        api_response = api_instance.add_contacts(tenant_id, campaign_id, contact_target_request)
        print("The response of CampaignControllerApi->add_contacts:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CampaignControllerApi->add_contacts: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **campaign_id** | **int**|  | 
 **contact_target_request** | [**ContactTargetRequest**](ContactTargetRequest.md)|  | 

### Return type

**Dict[str, int]**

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

# **create**
> CampaignResponse create(tenant_id, create_campaign_request)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.campaign_response import CampaignResponse
from holos_sdk.models.create_campaign_request import CreateCampaignRequest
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
    api_instance = holos_sdk.CampaignControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    create_campaign_request = holos_sdk.CreateCampaignRequest() # CreateCampaignRequest | 

    try:
        api_response = api_instance.create(tenant_id, create_campaign_request)
        print("The response of CampaignControllerApi->create:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CampaignControllerApi->create: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **create_campaign_request** | [**CreateCampaignRequest**](CreateCampaignRequest.md)|  | 

### Return type

[**CampaignResponse**](CampaignResponse.md)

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

# **get1**
> CampaignResponse get1(tenant_id, campaign_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.campaign_response import CampaignResponse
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
    api_instance = holos_sdk.CampaignControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    campaign_id = 56 # int | 

    try:
        api_response = api_instance.get1(tenant_id, campaign_id)
        print("The response of CampaignControllerApi->get1:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CampaignControllerApi->get1: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **campaign_id** | **int**|  | 

### Return type

[**CampaignResponse**](CampaignResponse.md)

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

# **list**
> List[CampaignResponse] list(tenant_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.campaign_response import CampaignResponse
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
    api_instance = holos_sdk.CampaignControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 

    try:
        api_response = api_instance.list(tenant_id)
        print("The response of CampaignControllerApi->list:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CampaignControllerApi->list: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 

### Return type

[**List[CampaignResponse]**](CampaignResponse.md)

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

# **pause**
> CampaignResponse pause(tenant_id, campaign_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.campaign_response import CampaignResponse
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
    api_instance = holos_sdk.CampaignControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    campaign_id = 56 # int | 

    try:
        api_response = api_instance.pause(tenant_id, campaign_id)
        print("The response of CampaignControllerApi->pause:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CampaignControllerApi->pause: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **campaign_id** | **int**|  | 

### Return type

[**CampaignResponse**](CampaignResponse.md)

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

# **progress**
> CampaignProgress progress(tenant_id, campaign_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.campaign_progress import CampaignProgress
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
    api_instance = holos_sdk.CampaignControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    campaign_id = 56 # int | 

    try:
        api_response = api_instance.progress(tenant_id, campaign_id)
        print("The response of CampaignControllerApi->progress:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CampaignControllerApi->progress: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **campaign_id** | **int**|  | 

### Return type

[**CampaignProgress**](CampaignProgress.md)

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

# **start**
> CampaignResponse start(tenant_id, campaign_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.campaign_response import CampaignResponse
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
    api_instance = holos_sdk.CampaignControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    campaign_id = 56 # int | 

    try:
        api_response = api_instance.start(tenant_id, campaign_id)
        print("The response of CampaignControllerApi->start:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CampaignControllerApi->start: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **campaign_id** | **int**|  | 

### Return type

[**CampaignResponse**](CampaignResponse.md)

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

# **summary1**
> CampaignConversionSummary summary1(tenant_id, campaign_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.campaign_conversion_summary import CampaignConversionSummary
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
    api_instance = holos_sdk.CampaignControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    campaign_id = 56 # int | 

    try:
        api_response = api_instance.summary1(tenant_id, campaign_id)
        print("The response of CampaignControllerApi->summary1:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CampaignControllerApi->summary1: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **campaign_id** | **int**|  | 

### Return type

[**CampaignConversionSummary**](CampaignConversionSummary.md)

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

# **targets**
> List[CampaignTargetResponse] targets(tenant_id, campaign_id)

### Example

* Basic Authentication (basicAuth):

```python
import holos_sdk
from holos_sdk.models.campaign_target_response import CampaignTargetResponse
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
    api_instance = holos_sdk.CampaignControllerApi(api_client)
    tenant_id = 'tenant_id_example' # str | 
    campaign_id = 56 # int | 

    try:
        api_response = api_instance.targets(tenant_id, campaign_id)
        print("The response of CampaignControllerApi->targets:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling CampaignControllerApi->targets: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **tenant_id** | **str**|  | 
 **campaign_id** | **int**|  | 

### Return type

[**List[CampaignTargetResponse]**](CampaignTargetResponse.md)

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

