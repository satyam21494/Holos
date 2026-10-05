# ReviewStatusResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**required** | **boolean** |  | [optional] [default to undefined]
**distinctReviewer** | **boolean** |  | [optional] [default to undefined]
**approved** | **boolean** |  | [optional] [default to undefined]
**blockedReason** | **string** |  | [optional] [default to undefined]
**reviews** | [**Array&lt;ReviewResponse&gt;**](ReviewResponse.md) |  | [optional] [default to undefined]

## Example

```typescript
import { ReviewStatusResponse } from '@holos/sdk';

const instance: ReviewStatusResponse = {
    required,
    distinctReviewer,
    approved,
    blockedReason,
    reviews,
};
```

[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)
