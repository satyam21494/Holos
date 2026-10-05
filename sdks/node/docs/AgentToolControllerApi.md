# AgentToolControllerApi

All URIs are relative to *http://localhost:8080*

|Method | HTTP request | Description|
|------------- | ------------- | -------------|
|[**list3**](#list3) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/tools | |

# **list3**
> Array<AgentToolResponse> list3()


### Example

```typescript
import {
    AgentToolControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new AgentToolControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)

const { status, data } = await apiInstance.list3(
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

**Array<AgentToolResponse>**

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

