# AgentToolResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**name** | **string** |  | [optional] [default to undefined]
**description** | **string** |  | [optional] [default to undefined]
**source** | **string** |  | [optional] [default to undefined]
**workflowKey** | **string** |  | [optional] [default to undefined]
**authLevel** | **string** |  | [optional] [default to undefined]
**piiClass** | **string** |  | [optional] [default to undefined]
**idempotency** | **string** |  | [optional] [default to undefined]
**confirmationRequired** | **boolean** |  | [optional] [default to undefined]
**timeoutMs** | **number** |  | [optional] [default to undefined]
**maxAttempts** | **number** |  | [optional] [default to undefined]
**auditEventType** | **string** |  | [optional] [default to undefined]
**handoffOnFailure** | **boolean** |  | [optional] [default to undefined]
**enabled** | **boolean** |  | [optional] [default to undefined]

## Example

```typescript
import { AgentToolResponse } from '@holos/sdk';

const instance: AgentToolResponse = {
    name,
    description,
    source,
    workflowKey,
    authLevel,
    piiClass,
    idempotency,
    confirmationRequired,
    timeoutMs,
    maxAttempts,
    auditEventType,
    handoffOnFailure,
    enabled,
};
```

[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)
