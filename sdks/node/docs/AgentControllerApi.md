# AgentControllerApi

All URIs are relative to *http://localhost:8080*

|Method | HTTP request | Description|
|------------- | ------------- | -------------|
|[**agent**](#agent) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId} | |
|[**agents**](#agents) | **GET** /api/v1/tenants/{tenantId}/agents | |
|[**createAgent**](#createagent) | **POST** /api/v1/tenants/{tenantId}/agents | |
|[**createVersion**](#createversion) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions | |
|[**promote**](#promote) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/promote | |
|[**publish**](#publish) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/publish | |
|[**releaseHistory**](#releasehistory) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/release-history | |
|[**review**](#review) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/reviews | |
|[**reviews**](#reviews) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/reviews | |
|[**rollback**](#rollback) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/rollback | |
|[**updateDraft**](#updatedraft) | **PUT** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId} | |
|[**version**](#version) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId} | |
|[**versions**](#versions) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/versions | |

# **agent**
> AgentDefinitionResponse agent()


### Example

```typescript
import {
    AgentControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new AgentControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)

const { status, data } = await apiInstance.agent(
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

**AgentDefinitionResponse**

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

# **agents**
> Array<AgentDefinitionResponse> agents()


### Example

```typescript
import {
    AgentControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new AgentControllerApi(configuration);

let tenantId: string; // (default to undefined)

const { status, data } = await apiInstance.agents(
    tenantId
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|


### Return type

**Array<AgentDefinitionResponse>**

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

# **createAgent**
> AgentDefinitionResponse createAgent(agentDefinitionCreateRequest)


### Example

```typescript
import {
    AgentControllerApi,
    Configuration,
    AgentDefinitionCreateRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new AgentControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentDefinitionCreateRequest: AgentDefinitionCreateRequest; //

const { status, data } = await apiInstance.createAgent(
    tenantId,
    agentDefinitionCreateRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **agentDefinitionCreateRequest** | **AgentDefinitionCreateRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|


### Return type

**AgentDefinitionResponse**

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

# **createVersion**
> AgentVersionResponse createVersion(agentVersionCreateRequest)


### Example

```typescript
import {
    AgentControllerApi,
    Configuration,
    AgentVersionCreateRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new AgentControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)
let agentVersionCreateRequest: AgentVersionCreateRequest; //

const { status, data } = await apiInstance.createVersion(
    tenantId,
    agentId,
    agentVersionCreateRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **agentVersionCreateRequest** | **AgentVersionCreateRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **agentId** | [**string**] |  | defaults to undefined|


### Return type

**AgentVersionResponse**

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

# **promote**
> AgentVersionResponse promote(agentVersionPromoteRequest)


### Example

```typescript
import {
    AgentControllerApi,
    Configuration,
    AgentVersionPromoteRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new AgentControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)
let versionId: string; // (default to undefined)
let agentVersionPromoteRequest: AgentVersionPromoteRequest; //

const { status, data } = await apiInstance.promote(
    tenantId,
    agentId,
    versionId,
    agentVersionPromoteRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **agentVersionPromoteRequest** | **AgentVersionPromoteRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **agentId** | [**string**] |  | defaults to undefined|
| **versionId** | [**string**] |  | defaults to undefined|


### Return type

**AgentVersionResponse**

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

# **publish**
> AgentVersionResponse publish(agentVersionPublishRequest)


### Example

```typescript
import {
    AgentControllerApi,
    Configuration,
    AgentVersionPublishRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new AgentControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)
let versionId: string; // (default to undefined)
let agentVersionPublishRequest: AgentVersionPublishRequest; //

const { status, data } = await apiInstance.publish(
    tenantId,
    agentId,
    versionId,
    agentVersionPublishRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **agentVersionPublishRequest** | **AgentVersionPublishRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **agentId** | [**string**] |  | defaults to undefined|
| **versionId** | [**string**] |  | defaults to undefined|


### Return type

**AgentVersionResponse**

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

# **releaseHistory**
> ReleaseHistoryResponse releaseHistory()


### Example

```typescript
import {
    AgentControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new AgentControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)

const { status, data } = await apiInstance.releaseHistory(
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

**ReleaseHistoryResponse**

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

# **review**
> ReviewStatusResponse review(reviewRequest)


### Example

```typescript
import {
    AgentControllerApi,
    Configuration,
    ReviewRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new AgentControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)
let versionId: string; // (default to undefined)
let reviewRequest: ReviewRequest; //

const { status, data } = await apiInstance.review(
    tenantId,
    agentId,
    versionId,
    reviewRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **reviewRequest** | **ReviewRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **agentId** | [**string**] |  | defaults to undefined|
| **versionId** | [**string**] |  | defaults to undefined|


### Return type

**ReviewStatusResponse**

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

# **reviews**
> ReviewStatusResponse reviews()


### Example

```typescript
import {
    AgentControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new AgentControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)
let versionId: string; // (default to undefined)

const { status, data } = await apiInstance.reviews(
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

**ReviewStatusResponse**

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

# **rollback**
> RollbackResponse rollback(rollbackRequest)


### Example

```typescript
import {
    AgentControllerApi,
    Configuration,
    RollbackRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new AgentControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)
let versionId: string; // (default to undefined)
let rollbackRequest: RollbackRequest; //

const { status, data } = await apiInstance.rollback(
    tenantId,
    agentId,
    versionId,
    rollbackRequest
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **rollbackRequest** | **RollbackRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **agentId** | [**string**] |  | defaults to undefined|
| **versionId** | [**string**] |  | defaults to undefined|


### Return type

**RollbackResponse**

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

# **updateDraft**
> AgentVersionResponse updateDraft(agentVersionUpdateRequest)


### Example

```typescript
import {
    AgentControllerApi,
    Configuration,
    AgentVersionUpdateRequest
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new AgentControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)
let versionId: string; // (default to undefined)
let agentVersionUpdateRequest: AgentVersionUpdateRequest; //
let ifMatch: string; // (optional) (default to undefined)

const { status, data } = await apiInstance.updateDraft(
    tenantId,
    agentId,
    versionId,
    agentVersionUpdateRequest,
    ifMatch
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **agentVersionUpdateRequest** | **AgentVersionUpdateRequest**|  | |
| **tenantId** | [**string**] |  | defaults to undefined|
| **agentId** | [**string**] |  | defaults to undefined|
| **versionId** | [**string**] |  | defaults to undefined|
| **ifMatch** | [**string**] |  | (optional) defaults to undefined|


### Return type

**AgentVersionResponse**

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

# **version**
> AgentVersionResponse version()


### Example

```typescript
import {
    AgentControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new AgentControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)
let versionId: string; // (default to undefined)

const { status, data } = await apiInstance.version(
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

**AgentVersionResponse**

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

# **versions**
> Array<AgentVersionResponse> versions()


### Example

```typescript
import {
    AgentControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new AgentControllerApi(configuration);

let tenantId: string; // (default to undefined)
let agentId: string; // (default to undefined)

const { status, data } = await apiInstance.versions(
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

**Array<AgentVersionResponse>**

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

