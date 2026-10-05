# CallSummaryNoteControllerApi

All URIs are relative to *http://localhost:8080*

|Method | HTTP request | Description|
|------------- | ------------- | -------------|
|[**addNote**](#addnote) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/notes | |
|[**generate**](#generate) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/summary/generate | |
|[**summary**](#summary) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/summary | |
|[**updateSummary**](#updatesummary) | **PUT** /api/v1/tenants/{tenantId}/calls/{sessionId}/summary | |

# **addNote**
> CallSummaryNote addNote(summaryRequest)


### Example

```typescript
import {
    CallSummaryNoteControllerApi,
    Configuration,
    SummaryRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CallSummaryNoteControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)
let summaryRequest: SummaryRequest; //

const { status, data } = await apiInstance.addNote(
    tenantId,
    sessionId,
    summaryRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **summaryRequest** | **SummaryRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **sessionId** | [**string**] |  | defaults to undefined|


### Return type

**CallSummaryNote**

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

# **generate**
> CallSummaryNote generate()


### Example

```typescript
import {
    CallSummaryNoteControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CallSummaryNoteControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)
let author: string; // (optional) (default to 'holos')

const { status, data } = await apiInstance.generate(
    tenantId,
    sessionId,
    author
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **sessionId** | [**string**] |  | defaults to undefined|
| **author** | [**string**] |  | (optional) defaults to 'holos'|


### Return type

**CallSummaryNote**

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
> Array<CallSummaryNote> summary()


### Example

```typescript
import {
    CallSummaryNoteControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CallSummaryNoteControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)

const { status, data } = await apiInstance.summary(
    tenantId,
    sessionId
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **sessionId** | [**string**] |  | defaults to undefined|


### Return type

**Array<CallSummaryNote>**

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

# **updateSummary**
> CallSummaryNote updateSummary(summaryRequest)


### Example

```typescript
import {
    CallSummaryNoteControllerApi,
    Configuration,
    SummaryRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CallSummaryNoteControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)
let summaryRequest: SummaryRequest; //

const { status, data } = await apiInstance.updateSummary(
    tenantId,
    sessionId,
    summaryRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **summaryRequest** | **SummaryRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **sessionId** | [**string**] |  | defaults to undefined|


### Return type

**CallSummaryNote**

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

