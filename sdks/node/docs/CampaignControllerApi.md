# CampaignControllerApi

All URIs are relative to *http://localhost:8080*

|Method | HTTP request | Description|
|------------- | ------------- | -------------|
|[**addContacts**](#addcontacts) | **POST** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/contacts | |
|[**create**](#create) | **POST** /api/v1/tenants/{tenantId}/campaigns | |
|[**get1**](#get1) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId} | |
|[**list**](#list) | **GET** /api/v1/tenants/{tenantId}/campaigns | |
|[**pause**](#pause) | **POST** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/pause | |
|[**progress**](#progress) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/progress | |
|[**start**](#start) | **POST** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/start | |
|[**summary1**](#summary1) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/summary | |
|[**targets**](#targets) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/targets | |

# **addContacts**
> { [key: string]: number; } addContacts(contactTargetRequest)


### Example

```typescript
import {
    CampaignControllerApi,
    Configuration,
    ContactTargetRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CampaignControllerApi(configuration);

let tenantId: string; // (default to undefined)
let campaignId: number; // (default to undefined)
let contactTargetRequest: ContactTargetRequest; //

const { status, data } = await apiInstance.addContacts(
    tenantId,
    campaignId,
    contactTargetRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **contactTargetRequest** | **ContactTargetRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **campaignId** | [**number**] |  | defaults to undefined|


### Return type

**{ [key: string]: number; }**

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: application/json
 - **Accept**: */*


### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
|**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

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

# **get1**
> CampaignResponse get1()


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

const { status, data } = await apiInstance.get1(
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

# **list**
> Array<CampaignResponse> list()


### Example

```typescript
import {
    CampaignControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CampaignControllerApi(configuration);

let tenantId: string; // (default to undefined)

const { status, data } = await apiInstance.list(
    tenantId
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|


### Return type

**Array<CampaignResponse>**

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

# **progress**
> CampaignProgress progress()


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

const { status, data } = await apiInstance.progress(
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

**CampaignProgress**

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

# **summary1**
> CampaignConversionSummary summary1()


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

const { status, data } = await apiInstance.summary1(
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

