# SessionMetadataControllerApi

All URIs are relative to *http://localhost:8080*

|Method | HTTP request | Description|
|------------- | ------------- | -------------|
|[**get**](#get) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/metadata | |
|[**upsert**](#upsert) | **PUT** /api/v1/tenants/{tenantId}/calls/{sessionId}/metadata | |

# **get**
> MetadataResponse get()


### Example

```typescript
import {
    SessionMetadataControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new SessionMetadataControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)

const { status, data } = await apiInstance.get(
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

**MetadataResponse**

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

# **upsert**
> MetadataResponse upsert(metadataRequest)


### Example

```typescript
import {
    SessionMetadataControllerApi,
    Configuration,
    MetadataRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new SessionMetadataControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)
let metadataRequest: MetadataRequest; //

const { status, data } = await apiInstance.upsert(
    tenantId,
    sessionId,
    metadataRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **metadataRequest** | **MetadataRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **sessionId** | [**string**] |  | defaults to undefined|


### Return type

**MetadataResponse**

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

