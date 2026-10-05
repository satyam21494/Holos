# RollbackTarget


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**version_id** | **str** |  | [optional] 
**version_number** | **int** |  | [optional] 
**last_live_at** | **datetime** |  | [optional] 

## Example

```python
from holos_sdk.models.rollback_target import RollbackTarget

# TODO update the JSON string below
json = "{}"
# create an instance of RollbackTarget from a JSON string
rollback_target_instance = RollbackTarget.from_json(json)
# print the JSON string representation of the object
print(RollbackTarget.to_json())

# convert the object into a dict
rollback_target_dict = rollback_target_instance.to_dict()
# create an instance of RollbackTarget from a dict
rollback_target_from_dict = RollbackTarget.from_dict(rollback_target_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


