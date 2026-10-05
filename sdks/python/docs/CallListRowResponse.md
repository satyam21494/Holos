# CallListRowResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**session_id** | **str** |  | [optional] 
**tenant_id** | **str** |  | [optional] 
**caller_phone_number** | **str** |  | [optional] 
**customer_id** | **str** |  | [optional] 
**status** | **str** |  | [optional] 
**current_intent** | **str** |  | [optional] 
**verification** | **str** |  | [optional] 
**escalation_required** | **bool** |  | [optional] 
**escalation_reason** | **str** |  | [optional] 
**started_at** | **datetime** |  | [optional] 
**ended_at** | **datetime** |  | [optional] 
**duration_seconds** | **int** |  | [optional] 
**last_tool_name** | **str** |  | [optional] 
**last_tool_reference** | **str** |  | [optional] 
**agent_version_id** | **str** |  | [optional] 
**confidence** | **float** |  | [optional] 

## Example

```python
from holos_sdk.models.call_list_row_response import CallListRowResponse

# TODO update the JSON string below
json = "{}"
# create an instance of CallListRowResponse from a JSON string
call_list_row_response_instance = CallListRowResponse.from_json(json)
# print the JSON string representation of the object
print(CallListRowResponse.to_json())

# convert the object into a dict
call_list_row_response_dict = call_list_row_response_instance.to_dict()
# create an instance of CallListRowResponse from a dict
call_list_row_response_from_dict = CallListRowResponse.from_dict(call_list_row_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


