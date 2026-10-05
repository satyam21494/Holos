# FlowNode


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**id** | **string** |  | [optional] [default to undefined]
**phase** | **string** |  | [optional] [default to undefined]
**workflowKey** | **string** |  | [optional] [default to undefined]
**toolName** | **string** |  | [optional] [default to undefined]
**x** | **number** |  | [optional] [default to undefined]
**y** | **number** |  | [optional] [default to undefined]
**label** | **string** |  | [optional] [default to undefined]
**successMessage** | **string** |  | [optional] [default to undefined]
**failureMessage** | **string** |  | [optional] [default to undefined]
**toolNode** | **boolean** |  | [optional] [readonly] [default to undefined]

## Example

```typescript
import { FlowNode } from '@holos/sdk';

const instance: FlowNode = {
    id,
    phase,
    workflowKey,
    toolName,
    x,
    y,
    label,
    successMessage,
    failureMessage,
    toolNode,
};
```

[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)
