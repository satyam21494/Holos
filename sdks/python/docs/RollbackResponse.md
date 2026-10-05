# RollbackResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**restored** | [**AgentVersionResponse**](AgentVersionResponse.md) |  | [optional] 
**retired_version_ids** | **List[str]** |  | [optional] 

## Example

```python
from holos_sdk.models.rollback_response import RollbackResponse

# TODO update the JSON string below
json = "{}"
# create an instance of RollbackResponse from a JSON string
rollback_response_instance = RollbackResponse.from_json(json)
# print the JSON string representation of the object
print(RollbackResponse.to_json())

# convert the object into a dict
rollback_response_dict = rollback_response_instance.to_dict()
# create an instance of RollbackResponse from a dict
rollback_response_from_dict = RollbackResponse.from_dict(rollback_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


