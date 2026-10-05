# CallHistoryControllerApi

All URIs are relative to *http://localhost:8080*

|Method | HTTP request | Description|
|------------- | ------------- | -------------|
|[**_export**](#_export) | **GET** /api/v1/tenants/{tenantId}/calls/export | |
|[**call**](#call) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId} | |
|[**calls**](#calls) | **GET** /api/v1/tenants/{tenantId}/calls | |
|[**transcript**](#transcript) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/transcript | |
|[**usage**](#usage) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/usage | |

# **_export**
> string _export()


### Example

```typescript
import {
    CallHistoryControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CallHistoryControllerApi(configuration);

let tenantId: string; // (default to undefined)
let status: 'ACTIVE' | 'COMPLETED'; // (optional) (default to undefined)
let intent: 'BALANCE_INQUIRY' | 'CARD_BLOCK' | 'LOAN_STATUS' | 'FRAUD_REPORT' | 'BRANCH_OR_ATM' | 'BILL_PAYMENT' | 'BILL_ENQUIRY' | 'OUTAGE_REPORT' | 'OUTAGE_STATUS' | 'METER_READING' | 'GENERAL_SUPPORT' | 'HUMAN_ESCALATION'; // (optional) (default to undefined)
let agentVersionId: string; // (optional) (default to undefined)
let from: string; // (optional) (default to undefined)
let to: string; // (optional) (default to undefined)
let query: string; // (optional) (default to undefined)

const { status, data } = await apiInstance._export(
    tenantId,
    status,
    intent,
    agentVersionId,
    from,
    to,
    query
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **status** | [**&#39;ACTIVE&#39; | &#39;COMPLETED&#39;**]**Array<&#39;ACTIVE&#39; &#124; &#39;COMPLETED&#39;>** |  | (optional) defaults to undefined|
| **intent** | [**&#39;BALANCE_INQUIRY&#39; | &#39;CARD_BLOCK&#39; | &#39;LOAN_STATUS&#39; | &#39;FRAUD_REPORT&#39; | &#39;BRANCH_OR_ATM&#39; | &#39;BILL_PAYMENT&#39; | &#39;BILL_ENQUIRY&#39; | &#39;OUTAGE_REPORT&#39; | &#39;OUTAGE_STATUS&#39; | &#39;METER_READING&#39; | &#39;GENERAL_SUPPORT&#39; | &#39;HUMAN_ESCALATION&#39;**]**Array<&#39;BALANCE_INQUIRY&#39; &#124; &#39;CARD_BLOCK&#39; &#124; &#39;LOAN_STATUS&#39; &#124; &#39;FRAUD_REPORT&#39; &#124; &#39;BRANCH_OR_ATM&#39; &#124; &#39;BILL_PAYMENT&#39; &#124; &#39;BILL_ENQUIRY&#39; &#124; &#39;OUTAGE_REPORT&#39; &#124; &#39;OUTAGE_STATUS&#39; &#124; &#39;METER_READING&#39; &#124; &#39;GENERAL_SUPPORT&#39; &#124; &#39;HUMAN_ESCALATION&#39;>** |  | (optional) defaults to undefined|
| **agentVersionId** | [**string**] |  | (optional) defaults to undefined|
| **from** | [**string**] |  | (optional) defaults to undefined|
| **to** | [**string**] |  | (optional) defaults to undefined|
| **query** | [**string**] |  | (optional) defaults to undefined|


### Return type

**string**

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: text/csv


### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
|**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **call**
> CallListRowResponse call()


### Example

```typescript
import {
    CallHistoryControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CallHistoryControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)

const { status, data } = await apiInstance.call(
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

**CallListRowResponse**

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

# **calls**
> CallListPageResponse calls()


### Example

```typescript
import {
    CallHistoryControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CallHistoryControllerApi(configuration);

let tenantId: string; // (default to undefined)
let status: 'ACTIVE' | 'COMPLETED'; // (optional) (default to undefined)
let intent: 'BALANCE_INQUIRY' | 'CARD_BLOCK' | 'LOAN_STATUS' | 'FRAUD_REPORT' | 'BRANCH_OR_ATM' | 'BILL_PAYMENT' | 'BILL_ENQUIRY' | 'OUTAGE_REPORT' | 'OUTAGE_STATUS' | 'METER_READING' | 'GENERAL_SUPPORT' | 'HUMAN_ESCALATION'; // (optional) (default to undefined)
let agentVersionId: string; // (optional) (default to undefined)
let from: string; // (optional) (default to undefined)
let to: string; // (optional) (default to undefined)
let query: string; // (optional) (default to undefined)
let page: number; // (optional) (default to 0)
let size: number; // (optional) (default to 50)

const { status, data } = await apiInstance.calls(
    tenantId,
    status,
    intent,
    agentVersionId,
    from,
    to,
    query,
    page,
    size
);
```

### Parameters

|Name | Type | Description  | Notes|
|------------- | ------------- | ------------- | -------------|
| **tenantId** | [**string**] |  | defaults to undefined|
| **status** | [**&#39;ACTIVE&#39; | &#39;COMPLETED&#39;**]**Array<&#39;ACTIVE&#39; &#124; &#39;COMPLETED&#39;>** |  | (optional) defaults to undefined|
| **intent** | [**&#39;BALANCE_INQUIRY&#39; | &#39;CARD_BLOCK&#39; | &#39;LOAN_STATUS&#39; | &#39;FRAUD_REPORT&#39; | &#39;BRANCH_OR_ATM&#39; | &#39;BILL_PAYMENT&#39; | &#39;BILL_ENQUIRY&#39; | &#39;OUTAGE_REPORT&#39; | &#39;OUTAGE_STATUS&#39; | &#39;METER_READING&#39; | &#39;GENERAL_SUPPORT&#39; | &#39;HUMAN_ESCALATION&#39;**]**Array<&#39;BALANCE_INQUIRY&#39; &#124; &#39;CARD_BLOCK&#39; &#124; &#39;LOAN_STATUS&#39; &#124; &#39;FRAUD_REPORT&#39; &#124; &#39;BRANCH_OR_ATM&#39; &#124; &#39;BILL_PAYMENT&#39; &#124; &#39;BILL_ENQUIRY&#39; &#124; &#39;OUTAGE_REPORT&#39; &#124; &#39;OUTAGE_STATUS&#39; &#124; &#39;METER_READING&#39; &#124; &#39;GENERAL_SUPPORT&#39; &#124; &#39;HUMAN_ESCALATION&#39;>** |  | (optional) defaults to undefined|
| **agentVersionId** | [**string**] |  | (optional) defaults to undefined|
| **from** | [**string**] |  | (optional) defaults to undefined|
| **to** | [**string**] |  | (optional) defaults to undefined|
| **query** | [**string**] |  | (optional) defaults to undefined|
| **page** | [**number**] |  | (optional) defaults to 0|
| **size** | [**number**] |  | (optional) defaults to 50|


### Return type

**CallListPageResponse**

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

# **transcript**
> TranscriptResponse transcript()


### Example

```typescript
import {
    CallHistoryControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CallHistoryControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)

const { status, data } = await apiInstance.transcript(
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

**TranscriptResponse**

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

# **usage**
> UsageBreakdownResponse usage()


### Example

```typescript
import {
    CallHistoryControllerApi,
    Configuration
} from '@holos/sdk';

const configuration = new Configuration();
const apiInstance = new CallHistoryControllerApi(configuration);

let tenantId: string; // (default to undefined)
let sessionId: string; // (default to undefined)

const { status, data } = await apiInstance.usage(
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

**UsageBreakdownResponse**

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

