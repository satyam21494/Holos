# LiveCallView


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**sessionId** | **string** |  | [optional] [default to undefined]
**tenantId** | **string** |  | [optional] [default to undefined]
**currentIntent** | **string** |  | [optional] [default to undefined]
**sentiment** | **string** |  | [optional] [default to undefined]
**escalationRequired** | **boolean** |  | [optional] [default to undefined]
**escalationReason** | **string** |  | [optional] [default to undefined]
**flaggedForReview** | **boolean** |  | [optional] [default to undefined]
**flagReason** | **string** |  | [optional] [default to undefined]
**verification** | **string** |  | [optional] [default to undefined]
**transcript** | **Array&lt;string&gt;** |  | [optional] [default to undefined]
**startedAt** | **string** |  | [optional] [default to undefined]
**confidence** | **number** |  | [optional] [default to undefined]
**operatorState** | **string** |  | [optional] [default to undefined]
**takeoverRequested** | **boolean** |  | [optional] [default to undefined]
**operatorUser** | **string** |  | [optional] [default to undefined]
**toolCalls** | [**Array&lt;LiveToolCall&gt;**](LiveToolCall.md) |  | [optional] [default to undefined]

## Example

```typescript
import { LiveCallView } from '@holos/sdk';

const instance: LiveCallView = {
    sessionId,
    tenantId,
    currentIntent,
    sentiment,
    escalationRequired,
    escalationReason,
    flaggedForReview,
    flagReason,
    verification,
    transcript,
    startedAt,
    confidence,
    operatorState,
    takeoverRequested,
    operatorUser,
    toolCalls,
};
```

[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)
