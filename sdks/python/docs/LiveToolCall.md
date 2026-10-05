# LiveToolCall


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**tool_call_id** | **str** |  | [optional] 
**tool_name** | **str** |  | [optional] 
**reference_id** | **str** |  | [optional] 
**status** | **str** |  | [optional] 
**started_at** | **datetime** |  | [optional] 
**completed_at** | **datetime** |  | [optional] 

## Example

```python
from holos_sdk.models.live_tool_call import LiveToolCall

# TODO update the JSON string below
json = "{}"
# create an instance of LiveToolCall from a JSON string
live_tool_call_instance = LiveToolCall.from_json(json)
# print the JSON string representation of the object
print(LiveToolCall.to_json())

# convert the object into a dict
live_tool_call_dict = live_tool_call_instance.to_dict()
# create an instance of LiveToolCall from a dict
live_tool_call_from_dict = LiveToolCall.from_dict(live_tool_call_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


