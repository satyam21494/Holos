# RecordingCallback


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**provider** | **str** |  | [optional] 
**provider_recording_id** | **str** |  | [optional] 
**storage_uri** | **str** |  | [optional] 
**duration_seconds** | **int** |  | [optional] 
**consent_captured** | **bool** |  | [optional] 

## Example

```python
from holos_sdk.models.recording_callback import RecordingCallback

# TODO update the JSON string below
json = "{}"
# create an instance of RecordingCallback from a JSON string
recording_callback_instance = RecordingCallback.from_json(json)
# print the JSON string representation of the object
print(RecordingCallback.to_json())

# convert the object into a dict
recording_callback_dict = recording_callback_instance.to_dict()
# create an instance of RecordingCallback from a dict
recording_callback_from_dict = RecordingCallback.from_dict(recording_callback_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


