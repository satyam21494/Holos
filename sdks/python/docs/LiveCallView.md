# LiveCallView


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**session_id** | **str** |  | [optional] 
**tenant_id** | **str** |  | [optional] 
**current_intent** | **str** |  | [optional] 
**sentiment** | **str** |  | [optional] 
**escalation_required** | **bool** |  | [optional] 
**escalation_reason** | **str** |  | [optional] 
**flagged_for_review** | **bool** |  | [optional] 
**flag_reason** | **str** |  | [optional] 
**verification** | **str** |  | [optional] 
**transcript** | **List[str]** |  | [optional] 
**started_at** | **datetime** |  | [optional] 
**confidence** | **float** |  | [optional] 
**operator_state** | **str** |  | [optional] 
**takeover_requested** | **bool** |  | [optional] 
**operator_user** | **str** |  | [optional] 
**tool_calls** | [**List[LiveToolCall]**](LiveToolCall.md) |  | [optional] 

## Example

```python
from holos_sdk.models.live_call_view import LiveCallView

# TODO update the JSON string below
json = "{}"
# create an instance of LiveCallView from a JSON string
live_call_view_instance = LiveCallView.from_json(json)
# print the JSON string representation of the object
print(LiveCallView.to_json())

# convert the object into a dict
live_call_view_dict = live_call_view_instance.to_dict()
# create an instance of LiveCallView from a dict
live_call_view_from_dict = LiveCallView.from_dict(live_call_view_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


