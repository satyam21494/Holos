# SupervisorAction


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**action_id** | **str** |  | [optional] 
**tenant_id** | **str** |  | [optional] 
**session_id** | **str** |  | [optional] 
**action_type** | **str** |  | [optional] 
**operator_user** | **str** |  | [optional] 
**target_user** | **str** |  | [optional] 
**message** | **str** |  | [optional] 
**provider** | **str** |  | [optional] 
**status** | **str** |  | [optional] 
**created_at** | **datetime** |  | [optional] 

## Example

```python
from holos_sdk.models.supervisor_action import SupervisorAction

# TODO update the JSON string below
json = "{}"
# create an instance of SupervisorAction from a JSON string
supervisor_action_instance = SupervisorAction.from_json(json)
# print the JSON string representation of the object
print(SupervisorAction.to_json())

# convert the object into a dict
supervisor_action_dict = supervisor_action_instance.to_dict()
# create an instance of SupervisorAction from a dict
supervisor_action_from_dict = SupervisorAction.from_dict(supervisor_action_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


