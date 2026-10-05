# LiveCallControllerApi

All URIs are relative to *http://localhost:8080*

|Method | HTTP request | Description|
|------------- | ------------- | -------------|
|[**accept**](#accept) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/accept | |
|[**liveCall**](#livecall) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/live | |
|[**liveCalls**](#livecalls) | **GET** /api/v1/tenants/{tenantId}/calls/live | |
|[**resume**](#resume) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/resume | |
|[**stream**](#stream) | **GET** /api/v1/tenants/{tenantId}/calls/stream | |
|[**takeover**](#takeover) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/takeover | |
|[**transfer**](#transfer) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/transfer | |

# **accept**
> LiveCallView accept()


### Example

```typescript
import {
    LiveCallControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new LiveCallControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)
let operator: string; // (optional) (default to 'operator')

const { status, data } = await apiInstance.accept(
    tenantId,
    sessionId,
    operator
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **sessionId** | [**string**] |  | defaults to undefined|
| **operator** | [**string**] |  | (optional) defaults to 'operator'|


### Return type

**LiveCallView**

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

# **liveCall**
> LiveCallView liveCall()


### Example

```typescript
import {
    LiveCallControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new LiveCallControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)

const { status, data } = await apiInstance.liveCall(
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

**LiveCallView**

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

# **liveCalls**
> Array<LiveCallView> liveCalls()


### Example

```typescript
import {
    LiveCallControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new LiveCallControllerApi(configuration);

let tenantId: string; // (default to undefined)

const { status, data } = await apiInstance.liveCalls(
    tenantId
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|


### Return type

**Array<LiveCallView>**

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

# **resume**
> LiveCallView resume()


### Example

```typescript
import {
    LiveCallControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new LiveCallControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)
let operator: string; // (optional) (default to 'operator')

const { status, data } = await apiInstance.resume(
    tenantId,
    sessionId,
    operator
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **sessionId** | [**string**] |  | defaults to undefined|
| **operator** | [**string**] |  | (optional) defaults to 'operator'|


### Return type

**LiveCallView**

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

# **stream**
> SseEmitter stream()


### Example

```typescript
import {
    LiveCallControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new LiveCallControllerApi(configuration);

let tenantId: string; // (default to undefined)

const { status, data } = await apiInstance.stream(
    tenantId
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|


### Return type

**SseEmitter**

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: text/event-stream


### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
|**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **takeover**
> LiveCallView takeover()


### Example

```typescript
import {
    LiveCallControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new LiveCallControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)
let operator: string; // (optional) (default to 'operator')

const { status, data } = await apiInstance.takeover(
    tenantId,
    sessionId,
    operator
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **sessionId** | [**string**] |  | defaults to undefined|
| **operator** | [**string**] |  | (optional) defaults to 'operator'|


### Return type

**LiveCallView**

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

# **transfer**
> LiveCallView transfer()


### Example

```typescript
import {
    LiveCallControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new LiveCallControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)
let operator: string; // (optional) (default to 'operator')

const { status, data } = await apiInstance.transfer(
    tenantId,
    sessionId,
    operator
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **sessionId** | [**string**] |  | defaults to undefined|
| **operator** | [**string**] |  | (optional) defaults to 'operator'|


### Return type

**LiveCallView**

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

