# TranscriptEntryResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**sequence_number** | **int** |  | [optional] 
**speaker** | **str** |  | [optional] 
**text** | **str** |  | [optional] 
**occurred_at** | **datetime** |  | [optional] 

## Example

```python
from holos_sdk.models.transcript_entry_response import TranscriptEntryResponse

# TODO update the JSON string below
json = "{}"
# create an instance of TranscriptEntryResponse from a JSON string
transcript_entry_response_instance = TranscriptEntryResponse.from_json(json)
# print the JSON string representation of the object
print(TranscriptEntryResponse.to_json())

# convert the object into a dict
transcript_entry_response_dict = transcript_entry_response_instance.to_dict()
# create an instance of TranscriptEntryResponse from a dict
transcript_entry_response_from_dict = TranscriptEntryResponse.from_dict(transcript_entry_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


