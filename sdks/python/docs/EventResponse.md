# EventResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**version_id** | **str** |  | [optional] 
**version_number** | **int** |  | [optional] 
**type** | **str** |  | [optional] 
**from_status** | **str** |  | [optional] 
**to_status** | **str** |  | [optional] 
**actor** | **str** |  | [optional] 
**note** | **str** |  | [optional] 
**created_at** | **datetime** |  | [optional] 

## Example

```python
from holos_sdk.models.event_response import EventResponse

# TODO update the JSON string below
json = "{}"
# create an instance of EventResponse from a JSON string
event_response_instance = EventResponse.from_json(json)
# print the JSON string representation of the object
print(EventResponse.to_json())

# convert the object into a dict
event_response_dict = event_response_instance.to_dict()
# create an instance of EventResponse from a dict
event_response_from_dict = EventResponse.from_dict(event_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


