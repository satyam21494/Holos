# CallRecordingMetadata


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**id** | **int** |  | [optional] 
**session_id** | **str** |  | [optional] 
**tenant_id** | **str** |  | [optional] 
**provider** | **str** |  | [optional] 
**provider_recording_id** | **str** |  | [optional] 
**storage_uri** | **str** |  | [optional] 
**duration_seconds** | **int** |  | [optional] 
**consent_captured** | **bool** |  | [optional] 
**encrypted_storage** | **bool** |  | [optional] 
**created_at** | **datetime** |  | [optional] 

## Example

```python
from holos_sdk.models.call_recording_metadata import CallRecordingMetadata

# TODO update the JSON string below
json = "{}"
# create an instance of CallRecordingMetadata from a JSON string
call_recording_metadata_instance = CallRecordingMetadata.from_json(json)
# print the JSON string representation of the object
print(CallRecordingMetadata.to_json())

# convert the object into a dict
call_recording_metadata_dict = call_recording_metadata_instance.to_dict()
# create an instance of CallRecordingMetadata from a dict
call_recording_metadata_from_dict = CallRecordingMetadata.from_dict(call_recording_metadata_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


