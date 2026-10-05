# VibeFlowStudioControllerApi

All URIs are relative to *http://localhost:8080*

|Method | HTTP request | Description|
|------------- | ------------- | -------------|
|[**apply**](#apply) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations/{generationId}/apply | |
|[**generate1**](#generate1) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations | |
|[**get2**](#get2) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations/{generationId} | |
|[**list2**](#list2) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations | |
|[**reject**](#reject) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations/{generationId}/reject | |

# **apply**
> VibeFlowApplyResponse apply(vibeFlowApplyRequest)


### Example

```typescript
import {
    VibeFlowStudioControllerApi,
    Configuration,
    VibeFlowApplyRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new VibeFlowStudioControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)
let generationId: string; // (default to undefined)
let vibeFlowApplyRequest: VibeFlowApplyRequest; //

const { status, data } = await apiInstance.apply(
    tenantId,
    agentId,
    generationId,
    vibeFlowApplyRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **vibeFlowApplyRequest** | **VibeFlowApplyRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **agentId** | [**string**] |  | defaults to undefined|
| **generationId** | [**string**] |  | defaults to undefined|


### Return type

**VibeFlowApplyResponse**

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

# **generate1**
> VibeFlowGenerationResponse generate1(vibeFlowGenerateRequest)


### Example

```typescript
import {
    VibeFlowStudioControllerApi,
    Configuration,
    VibeFlowGenerateRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new VibeFlowStudioControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)
let vibeFlowGenerateRequest: VibeFlowGenerateRequest; //

const { status, data } = await apiInstance.generate1(
    tenantId,
    agentId,
    vibeFlowGenerateRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **vibeFlowGenerateRequest** | **VibeFlowGenerateRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **agentId** | [**string**] |  | defaults to undefined|


### Return type

**VibeFlowGenerationResponse**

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

# **get2**
> VibeFlowGenerationResponse get2()


### Example

```typescript
import {
    VibeFlowStudioControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new VibeFlowStudioControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)
let generationId: string; // (default to undefined)

const { status, data } = await apiInstance.get2(
    tenantId,
    agentId,
    generationId
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **agentId** | [**string**] |  | defaults to undefined|
| **generationId** | [**string**] |  | defaults to undefined|


### Return type

**VibeFlowGenerationResponse**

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

# **list2**
> Array<VibeFlowGenerationResponse> list2()


### Example

```typescript
import {
    VibeFlowStudioControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new VibeFlowStudioControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)

const { status, data } = await apiInstance.list2(
    tenantId,
    agentId
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **agentId** | [**string**] |  | defaults to undefined|


### Return type

**Array<VibeFlowGenerationResponse>**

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

# **reject**
> VibeFlowGenerationResponse reject(vibeFlowRejectRequest)


### Example

```typescript
import {
    VibeFlowStudioControllerApi,
    Configuration,
    VibeFlowRejectRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new VibeFlowStudioControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)
let generationId: string; // (default to undefined)
let vibeFlowRejectRequest: VibeFlowRejectRequest; //

const { status, data } = await apiInstance.reject(
    tenantId,
    agentId,
    generationId,
    vibeFlowRejectRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **vibeFlowRejectRequest** | **VibeFlowRejectRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **agentId** | [**string**] |  | defaults to undefined|
| **generationId** | [**string**] |  | defaults to undefined|


### Return type

**VibeFlowGenerationResponse**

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

