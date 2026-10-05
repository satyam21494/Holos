# ReleaseHistoryResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**events** | [**List[EventResponse]**](EventResponse.md) |  | [optional] 
**rollback_targets** | [**List[RollbackTarget]**](RollbackTarget.md) |  | [optional] 

## Example

```python
from holos_sdk.models.release_history_response import ReleaseHistoryResponse

# TODO update the JSON string below
json = "{}"
# create an instance of ReleaseHistoryResponse from a JSON string
release_history_response_instance = ReleaseHistoryResponse.from_json(json)
# print the JSON string representation of the object
print(ReleaseHistoryResponse.to_json())

# convert the object into a dict
release_history_response_dict = release_history_response_instance.to_dict()
# create an instance of ReleaseHistoryResponse from a dict
release_history_response_from_dict = ReleaseHistoryResponse.from_dict(release_history_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


