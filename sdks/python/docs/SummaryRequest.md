# SummaryRequest


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**summary** | **str** |  | [optional] 
**outcome** | **str** |  | [optional] 
**intent** | **str** |  | [optional] 
**note_text** | **str** |  | [optional] 
**author** | **str** |  | [optional] 

## Example

```python
from holos_sdk.models.summary_request import SummaryRequest

# TODO update the JSON string below
json = "{}"
# create an instance of SummaryRequest from a JSON string
summary_request_instance = SummaryRequest.from_json(json)
# print the JSON string representation of the object
print(SummaryRequest.to_json())

# convert the object into a dict
summary_request_dict = summary_request_instance.to_dict()
# create an instance of SummaryRequest from a dict
summary_request_from_dict = SummaryRequest.from_dict(summary_request_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


