# CampaignControllerApi

All URIs are relative to *http://localhost:8080*

|Method | HTTP request | Description|
|------------- | ------------- | -------------|
|[**create**](#create) | **POST** /api/v1/tenants/{tenantId}/campaigns | |
|[**get**](#get) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId} | |
|[**pause**](#pause) | **POST** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/pause | |
|[**start**](#start) | **POST** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/start | |
|[**summary**](#summary) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/summary | |
|[**targets**](#targets) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/targets | |

# **create**
> CampaignResponse create(createCampaignRequest)


### Example

```typescript
import {
    CampaignControllerApi,
    Configuration,
    CreateCampaignRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CampaignControllerApi(configuration);

let tenantId: string; // (default to undefined)
let createCampaignRequest: CreateCampaignRequest; //

const { status, data } = await apiInstance.create(
    tenantId,
    createCampaignRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **createCampaignRequest** | **CreateCampaignRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|


### Return type

**CampaignResponse**

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: application/json
 - **Accept**: */*


### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
|**201** | Created |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **get**
> CampaignResponse get()


### Example

```typescript
import {
    CampaignControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CampaignControllerApi(configuration);

let tenantId: string; // (default to undefined)
let campaignId: number; // (default to undefined)

const { status, data } = await apiInstance.get(
    tenantId,
    campaignId
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **campaignId** | [**number**] |  | defaults to undefined|


### Return type

**CampaignResponse**

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: */*


### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
|**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **pause**
> CampaignResponse pause()


### Example

```typescript
import {
    CampaignControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CampaignControllerApi(configuration);

let tenantId: string; // (default to undefined)
let campaignId: number; // (default to undefined)

const { status, data } = await apiInstance.pause(
    tenantId,
    campaignId
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **campaignId** | [**number**] |  | defaults to undefined|


### Return type

**CampaignResponse**

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: */*


### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
|**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **start**
> CampaignResponse start()


### Example

```typescript
import {
    CampaignControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CampaignControllerApi(configuration);

let tenantId: string; // (default to undefined)
let campaignId: number; // (default to undefined)

const { status, data } = await apiInstance.start(
    tenantId,
    campaignId
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **campaignId** | [**number**] |  | defaults to undefined|


### Return type

**CampaignResponse**

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: */*


### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
|**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **summary**
> CampaignConversionSummary summary()


### Example

```typescript
import {
    CampaignControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CampaignControllerApi(configuration);

let tenantId: string; // (default to undefined)
let campaignId: number; // (default to undefined)

const { status, data } = await apiInstance.summary(
    tenantId,
    campaignId
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **campaignId** | [**number**] |  | defaults to undefined|


### Return type

**CampaignConversionSummary**

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: */*


### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
|**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **targets**
> Array<CampaignTargetResponse> targets()


### Example

```typescript
import {
    CampaignControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CampaignControllerApi(configuration);

let tenantId: string; // (default to undefined)
let campaignId: number; // (default to undefined)

const { status, data } = await apiInstance.targets(
    tenantId,
    campaignId
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **campaignId** | [**number**] |  | defaults to undefined|


### Return type

**Array<CampaignTargetResponse>**

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: */*


### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
|**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

