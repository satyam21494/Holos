# TransferOperationsControllerApi

All URIs are relative to *http://localhost:8080*

|Method | HTTP request | Description|
|------------- | ------------- | -------------|
|[**actions**](#actions) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/supervision/actions | |
|[**coaching**](#coaching) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/supervision/coaching | |
|[**transfer1**](#transfer1) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/supervision/transfer | |
|[**whisper**](#whisper) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/supervision/whisper | |

# **actions**
> Array<SupervisorAction> actions()


### Example

```typescript
import {
    TransferOperationsControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new TransferOperationsControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)

const { status, data } = await apiInstance.actions(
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

**Array<SupervisorAction>**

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

# **coaching**
> SupervisorAction coaching(supervisorRequest)


### Example

```typescript
import {
    TransferOperationsControllerApi,
    Configuration,
    SupervisorRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new TransferOperationsControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)
let supervisorRequest: SupervisorRequest; //

const { status, data } = await apiInstance.coaching(
    tenantId,
    sessionId,
    supervisorRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **supervisorRequest** | **SupervisorRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **sessionId** | [**string**] |  | defaults to undefined|


### Return type

**SupervisorAction**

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

# **transfer1**
> TransferResponse transfer1(transferRequest)


### Example

```typescript
import {
    TransferOperationsControllerApi,
    Configuration,
    TransferRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new TransferOperationsControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)
let transferRequest: TransferRequest; //

const { status, data } = await apiInstance.transfer1(
    tenantId,
    sessionId,
    transferRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **transferRequest** | **TransferRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **sessionId** | [**string**] |  | defaults to undefined|


### Return type

**TransferResponse**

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

# **whisper**
> SupervisorAction whisper(supervisorRequest)


### Example

```typescript
import {
    TransferOperationsControllerApi,
    Configuration,
    SupervisorRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new TransferOperationsControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)
let supervisorRequest: SupervisorRequest; //

const { status, data } = await apiInstance.whisper(
    tenantId,
    sessionId,
    supervisorRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **supervisorRequest** | **SupervisorRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **sessionId** | [**string**] |  | defaults to undefined|


### Return type

**SupervisorAction**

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

