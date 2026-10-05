# KnowledgeBaseControllerApi

All URIs are relative to *http://localhost:8080*

|Method | HTTP request | Description|
|------------- | ------------- | -------------|
|[**createKnowledgeBase**](#createknowledgebase) | **POST** /api/v1/tenants/{tenantId}/knowledge-bases | |
|[**enableScheduledSync**](#enablescheduledsync) | **POST** /api/v1/tenants/{tenantId}/knowledge-bases/{knowledgeBaseId}/sync-schedule | |
|[**ingestText**](#ingesttext) | **POST** /api/v1/tenants/{tenantId}/knowledge-bases/{knowledgeBaseId}/ingest/text | |
|[**ingestUrl**](#ingesturl) | **POST** /api/v1/tenants/{tenantId}/knowledge-bases/{knowledgeBaseId}/ingest/url | |
|[**knowledgeBase**](#knowledgebase) | **GET** /api/v1/tenants/{tenantId}/knowledge-bases/{knowledgeBaseId} | |
|[**knowledgeBases**](#knowledgebases) | **GET** /api/v1/tenants/{tenantId}/knowledge-bases | |
|[**search**](#search) | **GET** /api/v1/tenants/{tenantId}/knowledge-bases/{knowledgeBaseId}/search | |

# **createKnowledgeBase**
> KnowledgeBaseResponse createKnowledgeBase(knowledgeBaseCreateRequest)


### Example

```typescript
import {
    KnowledgeBaseControllerApi,
    Configuration,
    KnowledgeBaseCreateRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new KnowledgeBaseControllerApi(configuration);

let tenantId: string; // (default to undefined)
let knowledgeBaseCreateRequest: KnowledgeBaseCreateRequest; //

const { status, data } = await apiInstance.createKnowledgeBase(
    tenantId,
    knowledgeBaseCreateRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **knowledgeBaseCreateRequest** | **KnowledgeBaseCreateRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|


### Return type

**KnowledgeBaseResponse**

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

# **enableScheduledSync**
> KnowledgeBaseResponse enableScheduledSync(enableScheduledSyncRequest)


### Example

```typescript
import {
    KnowledgeBaseControllerApi,
    Configuration,
    EnableScheduledSyncRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new KnowledgeBaseControllerApi(configuration);

let tenantId: string; // (default to undefined)
let knowledgeBaseId: string; // (default to undefined)
let enableScheduledSyncRequest: EnableScheduledSyncRequest; //

const { status, data } = await apiInstance.enableScheduledSync(
    tenantId,
    knowledgeBaseId,
    enableScheduledSyncRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **enableScheduledSyncRequest** | **EnableScheduledSyncRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **knowledgeBaseId** | [**string**] |  | defaults to undefined|


### Return type

**KnowledgeBaseResponse**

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

# **ingestText**
> Array<KnowledgeBaseChunkResponse> ingestText(ingestTextRequest)


### Example

```typescript
import {
    KnowledgeBaseControllerApi,
    Configuration,
    IngestTextRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new KnowledgeBaseControllerApi(configuration);

let tenantId: string; // (default to undefined)
let knowledgeBaseId: string; // (default to undefined)
let ingestTextRequest: IngestTextRequest; //

const { status, data } = await apiInstance.ingestText(
    tenantId,
    knowledgeBaseId,
    ingestTextRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **ingestTextRequest** | **IngestTextRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **knowledgeBaseId** | [**string**] |  | defaults to undefined|


### Return type

**Array<KnowledgeBaseChunkResponse>**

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

# **ingestUrl**
> Array<KnowledgeBaseChunkResponse> ingestUrl(ingestUrlRequest)


### Example

```typescript
import {
    KnowledgeBaseControllerApi,
    Configuration,
    IngestUrlRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new KnowledgeBaseControllerApi(configuration);

let tenantId: string; // (default to undefined)
let knowledgeBaseId: string; // (default to undefined)
let ingestUrlRequest: IngestUrlRequest; //

const { status, data } = await apiInstance.ingestUrl(
    tenantId,
    knowledgeBaseId,
    ingestUrlRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **ingestUrlRequest** | **IngestUrlRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **knowledgeBaseId** | [**string**] |  | defaults to undefined|


### Return type

**Array<KnowledgeBaseChunkResponse>**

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

# **knowledgeBase**
> KnowledgeBaseResponse knowledgeBase()


### Example

```typescript
import {
    KnowledgeBaseControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new KnowledgeBaseControllerApi(configuration);

let tenantId: string; // (default to undefined)
let knowledgeBaseId: string; // (default to undefined)

const { status, data } = await apiInstance.knowledgeBase(
    tenantId,
    knowledgeBaseId
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **knowledgeBaseId** | [**string**] |  | defaults to undefined|


### Return type

**KnowledgeBaseResponse**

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

# **knowledgeBases**
> Array<KnowledgeBaseResponse> knowledgeBases()


### Example

```typescript
import {
    KnowledgeBaseControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new KnowledgeBaseControllerApi(configuration);

let tenantId: string; // (default to undefined)

const { status, data } = await apiInstance.knowledgeBases(
    tenantId
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|


### Return type

**Array<KnowledgeBaseResponse>**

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

# **search**
> Array<KnowledgeBaseSearchResultResponse> search()


### Example

```typescript
import {
    KnowledgeBaseControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new KnowledgeBaseControllerApi(configuration);

let tenantId: string; // (default to undefined)
let knowledgeBaseId: string; // (default to undefined)
let query: string; // (default to undefined)
let topK: number; // (optional) (default to 5)

const { status, data } = await apiInstance.search(
    tenantId,
    knowledgeBaseId,
    query,
    topK
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **knowledgeBaseId** | [**string**] |  | defaults to undefined|
| **query** | [**string**] |  | defaults to undefined|
| **topK** | [**number**] |  | (optional) defaults to 5|


### Return type

**Array<KnowledgeBaseSearchResultResponse>**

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

