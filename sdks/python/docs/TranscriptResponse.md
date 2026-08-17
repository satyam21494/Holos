# TranscriptResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**session_id** | **str** |  | [optional] 
**tenant_id** | **str** |  | [optional] 
**entries** | [**List[TranscriptEntryResponse]**](TranscriptEntryResponse.md) |  | [optional] 

## Example

```python
from holos_sdk.models.transcript_response import TranscriptResponse

# TODO update the JSON string below
json = "{}"
# create an instance of TranscriptResponse from a JSON string
transcript_response_instance = TranscriptResponse.from_json(json)
# print the JSON string representation of the object
print(TranscriptResponse.to_json())

# convert the object into a dict
transcript_response_dict = transcript_response_instance.to_dict()
# create an instance of TranscriptResponse from a dict
transcript_response_from_dict = TranscriptResponse.from_dict(transcript_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


