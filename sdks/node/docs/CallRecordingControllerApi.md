# CallRecordingControllerApi

All URIs are relative to *http://localhost:8080*

|Method | HTTP request | Description|
|------------- | ------------- | -------------|
|[**ingest**](#ingest) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/recordings | |
|[**list1**](#list1) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/recordings | |

# **ingest**
> CallRecordingMetadata ingest(recordingCallback)


### Example

```typescript
import {
    CallRecordingControllerApi,
    Configuration,
    RecordingCallback
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CallRecordingControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)
let recordingCallback: RecordingCallback; //

const { status, data } = await apiInstance.ingest(
    tenantId,
    sessionId,
    recordingCallback
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **recordingCallback** | **RecordingCallback**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **sessionId** | [**string**] |  | defaults to undefined|


### Return type

**CallRecordingMetadata**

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

# **list1**
> Array<CallRecordingMetadata> list1()


### Example

```typescript
import {
    CallRecordingControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CallRecordingControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)

const { status, data } = await apiInstance.list1(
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

**Array<CallRecordingMetadata>**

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

