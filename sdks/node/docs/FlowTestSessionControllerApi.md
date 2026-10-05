# FlowTestSessionControllerApi

All URIs are relative to *http://localhost:8080*

|Method | HTTP request | Description|
|------------- | ------------- | -------------|
|[**start1**](#start1) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/test-sessions | |

# **start1**
> FlowTestSessionResponse start1()


### Example

```typescript
import {
    FlowTestSessionControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new FlowTestSessionControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)
let versionId: string; // (default to undefined)

const { status, data } = await apiInstance.start1(
    tenantId,
    agentId,
    versionId
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **agentId** | [**string**] |  | defaults to undefined|
| **versionId** | [**string**] |  | defaults to undefined|


### Return type

**FlowTestSessionResponse**

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: */*


### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
|**201** | Created |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

