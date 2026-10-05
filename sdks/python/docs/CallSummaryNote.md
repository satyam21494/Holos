# CallSummaryNote


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**note_id** | **str** |  | [optional] 
**tenant_id** | **str** |  | [optional] 
**session_id** | **str** |  | [optional] 
**source** | **str** |  | [optional] 
**summary** | **str** |  | [optional] 
**outcome** | **str** |  | [optional] 
**intent** | **str** |  | [optional] 
**note_text** | **str** |  | [optional] 
**author** | **str** |  | [optional] 
**created_at** | **datetime** |  | [optional] 
**updated_at** | **datetime** |  | [optional] 

## Example

```python
from holos_sdk.models.call_summary_note import CallSummaryNote

# TODO update the JSON string below
json = "{}"
# create an instance of CallSummaryNote from a JSON string
call_summary_note_instance = CallSummaryNote.from_json(json)
# print the JSON string representation of the object
print(CallSummaryNote.to_json())

# convert the object into a dict
call_summary_note_dict = call_summary_note_instance.to_dict()
# create an instance of CallSummaryNote from a dict
call_summary_note_from_dict = CallSummaryNote.from_dict(call_summary_note_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


